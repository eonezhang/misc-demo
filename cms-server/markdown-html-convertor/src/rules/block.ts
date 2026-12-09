import type { Extension as FromMarkdownExtension, Handle } from 'mdast-util-from-markdown'
import type { Node } from 'mdast'
import type { Options as ToMarkdownOptions } from 'mdast-util-to-markdown'
import { markdownLineEnding } from 'micromark-util-character'
import { codes } from 'micromark-util-symbol'
import type { Code, Construct, Effects, Extension as MicromarkExtension, State } from 'micromark-util-types'
import type { ConversionRule, MarkdownBlockRuleOptions, MarkdownValues } from '../types.js'
import { snapshot } from './freeze.js'

declare module 'mdast' {
  interface BlockContentMap {
    markdownBlock: BlockData
  }

  interface RootContentMap {
    markdownBlock: BlockData
  }
}

declare module 'micromark-util-types' {
  interface TokenTypeMap {
    markdownBlock: 'markdownBlock'
    markdownBlockPrefix: 'markdownBlockPrefix'
    markdownBlockSeparator: 'markdownBlockSeparator'
    markdownBlockValue: 'markdownBlockValue'
  }

  interface Token {
    blockName?: string
    blockValues?: MarkdownValues
  }
}

export interface BlockData extends Node {
  type: 'markdownBlock'
  ruleName: string
  values: MarkdownValues
}

export function markdownBlockRule(options: MarkdownBlockRuleOptions): ConversionRule {
  const rule = snapshot(options)
  validateBlockOptions(rule)
  return snapshot({
    name: rule.name,
    kind: 'block' as const,
    blockOptions: rule,
    tagNames: rule.tagNames,
    nodeTypes: ['markdownBlock'],
  })
}

export function blockFromMarkdown(): FromMarkdownExtension {
  const enterBlock: Handle = function (token) {
    if (!token.blockName || !token.blockValues) {
      throw new Error('Markdown block metadata is missing from its token')
    }
    this.enter({ type: 'markdownBlock', ruleName: token.blockName, values: token.blockValues }, token)
  }
  const exitBlock: Handle = function (token) {
    this.exit(token)
  }
  return { enter: { markdownBlock: enterBlock }, exit: { markdownBlock: exitBlock } }
}

export function blockToMarkdown(rules: readonly MarkdownBlockRuleOptions[]): ToMarkdownOptions {
  const byName = new Map(rules.map(rule => [rule.name, rule]))
  return {
    handlers: {
      markdownBlock(node) {
        const block = node as BlockData
        const rule = byName.get(block.ruleName)
        if (!rule || !validateValues(block.values, rule)) {
          throw new Error(`Invalid custom Markdown block "${block.ruleName}"`)
        }
        return [rule.prefix, ...rule.fields.map(field => block.values[field])].join(rule.separator ?? ':')
      },
    },
  }
}

export function blockSyntax(rules: readonly MarkdownBlockRuleOptions[]): MicromarkExtension {
  if (rules.length === 0) throw new TypeError('At least one Markdown block rule is required')
  const flow: NonNullable<MicromarkExtension['flow']> = {}
  for (const rule of rules) {
    const marker = rule.prefix.codePointAt(0)
    if (marker === undefined) throw new TypeError(`Rule "${rule.name}" needs a prefix`)
    const construct: Construct = { tokenize: createTokenizer(rule), concrete: true }
    const existing = flow[marker]
    flow[marker] = Array.isArray(existing) ? [...existing, construct] : existing ? [existing, construct] : [construct]
  }
  return { flow }
}

function createTokenizer(rule: MarkdownBlockRuleOptions) {
  return function tokenizeBlock(effects: Effects, ok: State, nok: State): State {
    const separator = rule.separator ?? ':'
    const prefix = [...`${rule.prefix}${separator}`]
    const prefixLength = prefix.length
    let prefixIndex = 0
    let fieldIndex = 0
    let value = ''
    const values: MarkdownValues = {}

    effects.enter('markdownBlock')
    effects.enter('markdownBlockPrefix')
    return consumePrefix

    function consumePrefix(code: Code): State | undefined {
      if (prefixIndex === prefixLength) {
        effects.exit('markdownBlockPrefix')
        return startValue(code)
      }
      if (code !== null && code === prefix[prefixIndex]?.codePointAt(0)) {
        effects.consume(code)
        prefixIndex++
        return consumePrefix
      }
      return nok(code)
    }

    function startValue(code: Code): State | undefined {
      if (code === codes.eof || markdownLineEnding(code)) return nok(code)
      effects.enter('markdownBlockValue')
      return consumeValue(code)
    }

    function consumeValue(code: Code): State | undefined {
      if (code === codes.eof || markdownLineEnding(code)) {
        effects.exit('markdownBlockValue')
        return end(code)
      }
      if (code === null || code < 0) return nok(code)
      if (String.fromCodePoint(code) === separator && fieldIndex < rule.fields.length - 1 && value.length > 0) {
        effects.exit('markdownBlockValue')
        values[rule.fields[fieldIndex]] = value
        value = ''
        fieldIndex++
        effects.enter('markdownBlockSeparator')
        effects.consume(code)
        effects.exit('markdownBlockSeparator')
        return startValue
      }
      effects.consume(code)
      value += String.fromCodePoint(code)
      return consumeValue
    }

    function end(code: Code): State | undefined {
      if (fieldIndex !== rule.fields.length - 1 || value.length === 0) return nok(code)
      values[rule.fields[fieldIndex]] = value
      if (!validateValues(values, rule)) return nok(code)
      const token = effects.exit('markdownBlock')
      token.blockName = rule.name
      token.blockValues = values
      return ok(code)
    }
  }
}

export function blockNode(ruleName: string, values: MarkdownValues): BlockData {
  return { type: 'markdownBlock', ruleName, values }
}

export function validateValues(values: MarkdownValues, rule: MarkdownBlockRuleOptions): boolean {
  if (rule.fields.some(field => typeof values[field] !== 'string' || values[field].length === 0)) return false
  return rule.validate ? rule.validate(values) : true
}

function validateBlockOptions(options: MarkdownBlockRuleOptions): void {
  if (!options || !/^[a-z][a-z0-9-]*$/.test(options.name)) {
    throw new TypeError('A block rule needs a lower-case, hyphenated name')
  }
  if (!options.prefix || /[\r\n]/.test(options.prefix) || !/^\p{P}/u.test(options.prefix)) {
    throw new TypeError(`Rule "${options.name}" prefix must start with punctuation and contain no newlines`)
  }
  const separator = options.separator ?? ':'
  if (separator.length !== 1 || /[\s0-9A-Za-z]/.test(separator)) {
    throw new TypeError(`Rule "${options.name}" separator must be one punctuation character`)
  }
  if (!Array.isArray(options.fields) || options.fields.length === 0) {
    throw new TypeError(`Rule "${options.name}" needs at least one field`)
  }
  const fields = new Set<string>()
  for (const field of options.fields) {
    if (!/^[a-z][a-z0-9-]*$/.test(field) || fields.has(field)) {
      throw new TypeError(`Rule "${options.name}" has an invalid or duplicate field "${field}"`)
    }
    fields.add(field)
  }
  if (!Array.isArray(options.tagNames) || options.tagNames.length === 0) {
    throw new TypeError(`Rule "${options.name}" needs its target HTML tagNames`)
  }
  if (typeof options.toHtml !== 'function' || typeof options.fromHtml !== 'function') {
    throw new TypeError(`Rule "${options.name}" needs toHtml and fromHtml functions`)
  }
}
