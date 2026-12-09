import { directiveFromMarkdown, directiveToMarkdown } from 'mdast-util-directive'
import { directive } from 'micromark-extension-directive'
import type { Code, Construct, Effects, Extension as MicromarkExtension, State } from 'micromark-util-types'
import { codes } from 'micromark-util-symbol'
import { markdownLineEnding } from 'micromark-util-character'
import type { LeafDirective } from 'mdast-util-directive'
import type { Handle as ToMarkdownHandle } from 'mdast-util-to-markdown'
import type { ConversionRule, DirectiveBlock, DirectiveBlockRuleOptions, LeafDirectiveBlock, MarkdownBlockRuleOptions } from '../types.js'
import { asDirectiveBlock, directiveIsValid } from './directive.js'
import { blockFromMarkdown, blockNode, blockSyntax, blockToMarkdown, validateValues } from './block.js'
import { snapshot } from './freeze.js'
import type { ElementContent } from 'hast'

export function compileRules(rules: readonly ConversionRule[]): ConversionRule[] {
  const names = new Set<string>()
  const prefixes = new Set<string>()
  const directives = new Set<string>()
  const targets = new Set<string>()
  for (const rule of rules) {
    if (!rule || typeof rule.name !== 'string' || !/^[a-z][a-z0-9-]*$/.test(rule.name) || names.has(rule.name)) {
      throw new TypeError(`Duplicate or invalid conversion rule: ${rule?.name ?? 'unknown'}`)
    }
    if (rule.kind !== undefined && rule.kind !== 'block' && rule.kind !== 'directive') {
      throw new TypeError(`Invalid conversion rule kind for "${rule.name}"`)
    }
    if (rule.kind === 'block' ? !rule.blockOptions : rule.kind === 'directive' ? !rule.directiveOptions
      : rule.blockOptions !== undefined || rule.directiveOptions !== undefined) {
      throw new TypeError(`Conversion rule "${rule.name}" does not match its kind`)
    }
    validateRuleFields(rule)
    names.add(rule.name)
    if (rule.kind === 'block' && rule.blockOptions) {
      const prefix = rule.blockOptions.prefix
      if (prefixes.has(prefix)) throw new TypeError(`Duplicate Markdown block prefix: ${prefix}`)
      prefixes.add(prefix)
    }
    if (rule.kind === 'directive' && rule.directiveOptions) {
      if (directives.has(rule.directiveOptions.directive)) {
        throw new TypeError(`Duplicate directive: ${rule.directiveOptions.directive}`)
      }
      directives.add(rule.directiveOptions.directive)
    }
    if (rule.tagNames) {
      for (const tag of rule.tagNames) {
        if (targets.has(tag)) throw new TypeError(`Duplicate HTML target for conversion rule "${rule.name}": ${tag}`)
        targets.add(tag)
      }
    }
  }

  const result: ConversionRule[] = []
  const blocks = rules.filter(rule => rule.kind === 'block' && rule.blockOptions)
  const blockOptions = blocks.map(rule => rule.blockOptions as MarkdownBlockRuleOptions)
  if (blockOptions.length > 0) {
    result.push({
      name: 'markdownBlock',
      kind: 'block',
      syntax: blockSyntax(blockOptions),
      fromMarkdown: blockFromMarkdown(),
      toMarkdown: blockToMarkdown(blockOptions),
      nodeTypes: ['markdownBlock'],
      tagNames: blockOptions.flatMap(rule => rule.tagNames),
      toHast(node) {
        if (node.type !== 'markdownBlock') return undefined
        const rule = blockOptions.find(candidate => candidate.name === node.ruleName)
        if (!rule || !validateValues(node.values, rule)) return undefined
        return rule.toHtml({ values: node.values })
      },
      fromHast(element) {
        for (const rule of blockOptions) {
          const block = rule.fromHtml(element)
          if (block && validateValues(block.values, rule)) return blockNode(rule.name, block.values)
        }
        return undefined
      },
    })
  }

  const directiveOptions = rules.filter(rule => rule.kind === 'directive' && rule.directiveOptions)
    .map(rule => rule.directiveOptions as DirectiveBlockRuleOptions)
  if (directiveOptions.length > 0) {
    const legacyOptions = directiveOptions.filter(rule => rule.legacy)
    if (legacyOptions.length > 0) {
      result.push({
        name: 'cms-legacy-directive',
        syntax: legacyDirectiveSyntax(legacyOptions),
        fromMarkdown: {
          enter: {
            cmsLegacyDirective(token) {
              if (!token.cmsDirective) throw new Error('CMS directive metadata is missing from its token')
              this.enter(token.cmsDirective, token)
            },
          },
          exit: {
            cmsLegacyDirective(token) {
              this.exit(token)
            },
          },
        },
      })
    }
    result.push({
      name: 'directive',
      kind: 'directive',
      syntax: directive(),
      fromMarkdown: directiveFromMarkdown(),
      toMarkdown: directiveOutput(directiveOptions),
      nodeTypes: ['containerDirective', 'leafDirective'],
      tagNames: [...new Set(directiveOptions.flatMap(rule => rule.tagNames))],
      toHast(node, state) {
        const block = asDirectiveBlock(node)
        if (!block || !('children' in node)) return undefined
        const rule = directiveOptions.find(candidate => candidate.directive === block.name)
        if (!rule || !directiveIsValid(block, rule)) return undefined
        const rendered = rule.toHtml(block)
        const nodes = Array.isArray(rendered) ? rendered : [rendered]
        const renderedChildren = node.children.length > 0 ? state.all(node) : []
        return nodes.map((child): ElementContent => child.type === 'element' && child.children.length === 0
          ? { ...child, properties: { ...child.properties }, children: renderedChildren }
          : child)
      },
      fromHast(element, state) {
        for (const rule of directiveOptions) {
          const block = rule.fromHtml(element)
          if (block && directiveIsValid(block, rule)) {
            if (block.type === 'leafDirective') {
              return { type: 'leafDirective', name: block.name, attributes: block.attributes, children: block.children }
            }
            const children = block.children.length > 0 ? block.children : state.all(element)
            return {
              type: 'containerDirective',
              name: block.name,
              attributes: block.attributes,
              children: state.toFlow(children),
            }
          }
        }
        return undefined
      },
    })
  }
  result.push(...rules.filter(rule => !rule.kind).map(rule => snapshot(rule)))
  return result
}

function validateRuleFields(rule: ConversionRule): void {
  for (const field of ['syntax', 'fromMarkdown', 'toMarkdown'] as const) {
    const value = rule[field]
    if (value !== undefined && (typeof value !== 'object' || value === null || Array.isArray(value))) {
      throw new TypeError(`Conversion rule "${rule.name}" has an invalid ${field}`)
    }
  }
  for (const field of ['toHast', 'fromHast'] as const) {
    if (rule[field] !== undefined && typeof rule[field] !== 'function') {
      throw new TypeError(`Conversion rule "${rule.name}" has an invalid ${field}`)
    }
  }
  for (const [field, pattern] of [['tagNames', /^[a-z][a-z0-9-]*$/], ['nodeTypes', /^[A-Za-z][A-Za-z0-9]*$/]] as const) {
    const values = rule[field]
    if (values !== undefined && (!Array.isArray(values) || values.length === 0
      || values.some(value => typeof value !== 'string' || !pattern.test(value)))) {
      throw new TypeError(`Conversion rule "${rule.name}" has invalid ${field}`)
    }
  }
}

function directiveOutput(rules: readonly DirectiveBlockRuleOptions[]) {
  const standard = directiveToMarkdown()
  const standardHandlers = standard.handlers
  if (!standardHandlers?.leafDirective) throw new Error('Directive Markdown handlers are unavailable')
  const leafDirective = standardHandlers.leafDirective
  const legacyNames = new Set(rules.filter(rule => rule.legacy).map(rule => rule.directive))
  return {
    ...standard,
    handlers: {
      ...standardHandlers,
      leafDirective: ((node: LeafDirective, parent, state, info) => {
        if (!legacyNames.has(node.name)) return leafDirective(node, parent, state, info)
        const { id, ...rest } = node.attributes ?? {}
        const attributes = Object.entries(rest).map(([key, value]) => `${key}=${value ?? ''}`).join(' ')
        return `:::${node.name}{${id ?? ''}${attributes ? ` ${attributes}` : ''}}:::`
      }) satisfies ToMarkdownHandle,
    },
  }
}

function legacyDirectiveSyntax(rules: readonly DirectiveBlockRuleOptions[]): MicromarkExtension {
  return {
    flow: {
      [codes.colon]: rules.map((rule): Construct => ({
        tokenize: createLegacyTokenizer(rule),
        concrete: true,
      })),
    },
  }
}

function createLegacyTokenizer(rule: DirectiveBlockRuleOptions) {
  return function tokenizeLegacy(effects: Effects, ok: State, nok: State): State {
    let value = ''
    effects.enter('cmsLegacyDirective')
    return read

    function read(code: Code): State | undefined {
      if (code === codes.eof || markdownLineEnding(code)) return finish(code)
      if (code === null || code < 0) return nok(code)
      value += String.fromCodePoint(code)
      effects.consume(code)
      return read
    }

    function finish(code: Code): State | undefined {
      const match = /^:::([a-z][a-z0-9_-]*)\{([^{}\r\n]*)\}:::$/.exec(value)
      if (!match || match[1] !== rule.directive || !/^[1-9][0-9]*(?:[ \t]+[a-zA-Z_:][-\w:.]*=[^\s]+)*$/.test(match[2])) return nok(code)
      const [id, ...pairs] = match[2].split(/[ \t]+/)
      const attributes: DirectiveBlock['attributes'] = { id }
      for (const pair of pairs) {
        const index = pair.indexOf('=')
        attributes[pair.slice(0, index)] = pair.slice(index + 1).replace(/^(['"])(.*)\1$/, '$2')
      }
      const block: LeafDirectiveBlock = { name: rule.directive, type: 'leafDirective', attributes, children: [] }
      if (!directiveIsValid(block, rule)) return nok(code)
      const token = effects.exit('cmsLegacyDirective')
      token.cmsDirective = { type: 'leafDirective', name: block.name, attributes: block.attributes, children: [] }
      return ok(code)
    }
  }
}
