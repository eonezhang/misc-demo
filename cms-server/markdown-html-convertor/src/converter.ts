import type { Schema } from 'hast-util-sanitize'
import { gfmToMarkdown } from 'mdast-util-gfm'
import rehypeParse from 'rehype-parse'
import rehypeRaw from 'rehype-raw'
import rehypeRemark from 'rehype-remark'
import rehypeSanitize, { defaultSchema } from 'rehype-sanitize'
import rehypeStringify from 'rehype-stringify'
import remarkGfm from 'remark-gfm'
import remarkParse from 'remark-parse'
import remarkRehype from 'remark-rehype'
import remarkStringify from 'remark-stringify'
import { unified } from 'unified'
import type { Processor } from 'unified'
import type { Root as MdastRoot } from 'mdast'
import type { VFile } from 'vfile'
import { markdownHandlers, htmlHandlers } from './ast.js'
import type { ConversionRule, Converter, ConverterOptions } from './types.js'
import { compileRules } from './rules/compile.js'
import { mediaImageRule } from './rules/media-block.js'
import { snapshot } from './rules/freeze.js'

const safeSchema: Schema = {
  ...defaultSchema,
  tagNames: [...(defaultSchema.tagNames ?? []), 'audio', 'video'],
  protocols: {
    ...defaultSchema.protocols,
    src: [...(defaultSchema.protocols?.src ?? []), 'media'],
    poster: ['media'],
  },
  attributes: {
    ...defaultSchema.attributes,
    audio: ['controls', 'preload', 'src'],
    video: ['controls', 'preload', 'src', 'poster'],
    img: [...(defaultSchema.attributes?.img ?? []), 'src', 'alt', 'title'],
  },
}

export function createConverter(options: ConverterOptions = {}): Converter {
  if (!options || typeof options !== 'object') throw new TypeError('Converter options must be an object')
  if (options.rules !== undefined && !Array.isArray(options.rules)) throw new TypeError('Converter rules must be an array')
  const compiled = compileRules(options.rules ?? [])
  const sanitize = snapshot(options.sanitize ? mergeSchema(safeSchema, options.sanitize) : safeSchema)
  const remark = unified().use(registerMarkdownExtensions, compiled).use(remarkParse).use(remarkGfm)
    .use(options.remarkPlugins ?? [])
    .use(remarkRehypeSource, compiled)
    .use(rehypeRaw)
    .use(rehypeSanitize, sanitize)
    .use(rehypeStringify)
  const html = unified().use(rehypeParse, { fragment: true }).use(options.rehypePlugins ?? [])
    .use(rehypeRemark, { handlers: htmlHandlers([...compiled, mediaImageRule()]) })
    .use(registerMarkdownOutput, compiled).use(remarkStringify, { bullet: '-', fences: true })

  return Object.freeze({
    markdownToHtml(input: string): string {
      assertString(input, 'Markdown')
      return String(remark.processSync({ value: input }))
    },
    htmlToMarkdown(input: string): string {
      assertString(input, 'HTML')
      return String(html.processSync({ value: input })).trimEnd()
    },
  })
}

function remarkRehypeSource(this: Processor, rules: readonly ConversionRule[]) {
  return (tree: MdastRoot, file: VFile) => remarkRehype({
    allowDangerousHtml: true,
    handlers: markdownHandlers(rules, String(file.value)),
  })(tree, file)
}

function registerMarkdownExtensions(this: Processor, rules: readonly ConversionRule[]): void {
  const data = this.data()
  const syntax = data.micromarkExtensions ?? []
  const fromMarkdown = data.fromMarkdownExtensions ?? []
  syntax.push(...rules.flatMap(rule => rule.syntax ? [rule.syntax] : []))
  fromMarkdown.push(...rules.flatMap(rule => rule.fromMarkdown ? [rule.fromMarkdown] : []))
  data.micromarkExtensions = syntax
  data.fromMarkdownExtensions = fromMarkdown
}

function registerMarkdownOutput(this: Processor, rules: readonly ConversionRule[]): void {
  const data = this.data()
  const extensions = data.toMarkdownExtensions ?? []
  extensions.push(gfmToMarkdown(), ...rules.flatMap(rule => rule.toMarkdown ? [rule.toMarkdown] : []))
  data.toMarkdownExtensions = extensions
}

function mergeSchema(base: Schema, extension: Schema): Schema {
  const attributes = { ...base.attributes }
  for (const [tag, values] of Object.entries(extension.attributes ?? {})) {
    const existing = base.attributes?.[tag] ?? []
    const overridden = new Set(values.map(value => typeof value === 'string' ? value : value[0]))
    attributes[tag] = [
      ...existing.filter(value => !overridden.has(typeof value === 'string' ? value : value[0])),
      ...values,
    ]
  }
  const protocols = { ...base.protocols }
  for (const [property, values] of Object.entries(extension.protocols ?? {})) {
    protocols[property] = [...new Set([...(base.protocols?.[property] ?? []), ...(values ?? [])])]
  }
  return {
    ...base,
    ...extension,
    tagNames: extension.tagNames ? [...new Set([...(base.tagNames ?? []), ...extension.tagNames])] : base.tagNames,
    attributes,
    protocols,
  }
}

function assertString(value: unknown, label: string): asserts value is string {
  if (typeof value !== 'string') throw new TypeError(`${label} input must be a string`)
}
