import type { Element } from 'hast'
import type { Nodes } from 'mdast'
import type { LeafDirective } from 'mdast-util-directive'
import type { ConversionRule, DirectiveBlock, DirectiveBlockRuleOptions, LeafDirectiveBlock } from '../types.js'
import { snapshot } from './freeze.js'

declare module 'micromark-util-types' {
  interface TokenTypeMap {
    cmsLegacyDirective: 'cmsLegacyDirective'
  }

  interface Token {
    cmsDirective?: LeafDirective
  }
}

export function directiveBlockRule(options: DirectiveBlockRuleOptions): ConversionRule {
  if (!options || !/^[a-z][a-z0-9-]*$/.test(options.name)
    || !/^[a-z][a-z0-9-]*$/.test(options.directive)) {
    throw new TypeError('A directive rule needs lower-case, hyphenated name and directive')
  }
  if (!Array.isArray(options.tagNames) || options.tagNames.length === 0) {
    throw new TypeError(`Directive rule "${options.name}" needs its target HTML tagNames`)
  }
  if (typeof options.toHtml !== 'function' || typeof options.fromHtml !== 'function') {
    throw new TypeError(`Directive rule "${options.name}" needs toHtml and fromHtml functions`)
  }
  const rule = snapshot(options)
  return snapshot({
    name: rule.name,
    kind: 'directive' as const,
    directiveOptions: rule,
    tagNames: rule.tagNames,
    nodeTypes: ['containerDirective', 'leafDirective'],
  })
}

export function asDirectiveBlock(node: Nodes): DirectiveBlock | LeafDirectiveBlock | undefined {
  if (node.type !== 'containerDirective' && node.type !== 'leafDirective') return undefined
  if (node.type === 'leafDirective') {
    return { name: node.name, type: node.type, attributes: node.attributes ?? {}, children: node.children }
  }
  return { name: node.name, type: node.type, attributes: node.attributes ?? {}, children: node.children }
}

export function directiveIsValid(block: DirectiveBlock | LeafDirectiveBlock, options: DirectiveBlockRuleOptions): boolean {
  return block.name === options.directive && (options.validate ? options.validate(block) : true)
}

export function element(
  tagName: string,
  properties: Element['properties'] = {},
  children: Element['children'] = [],
): Element {
  return { type: 'element', tagName, properties, children }
}

export function positiveInteger(value: string | null | undefined): boolean {
  return typeof value === 'string' && /^[1-9][0-9]*$/.test(value)
}
