import type { ElementContent, Element, Nodes as HastNodes } from 'hast'
import type { Nodes as MdastNodes, PhrasingContent, RootContent } from 'mdast'
import type { Extension as FromMarkdownExtension } from 'mdast-util-from-markdown'
import type { Options as ToMarkdownOptions } from 'mdast-util-to-markdown'
import type { Schema } from 'hast-util-sanitize'
import type { Extension as MicromarkExtension } from 'micromark-util-types'
import type { ContainerDirective } from 'mdast-util-directive'
import type { PluggableList } from 'unified'

export type MarkdownValues = Record<string, string>
export type DirectiveAttributes = Record<string, string | null | undefined>
export interface MarkdownBlock { values: MarkdownValues }
export interface DirectiveBlock {
  name: string
  type?: 'containerDirective'
  attributes: DirectiveAttributes
  children: RootContent[]
}
export interface LeafDirectiveBlock extends Omit<DirectiveBlock, 'type' | 'children'> {
  type: 'leafDirective'
  children: PhrasingContent[]
}

export interface MarkdownBlockRuleOptions {
  name: string
  prefix: string
  separator?: string
  fields: readonly string[]
  tagNames: readonly string[]
  validate?: (values: MarkdownValues) => boolean
  toHtml: (block: MarkdownBlock) => Element | ElementContent[]
  fromHtml: (element: Element) => MarkdownBlock | undefined
}

export interface DirectiveBlockRuleOptions {
  name: string
  directive: string
  legacy?: boolean
  tagNames: readonly string[]
  validate?: (block: DirectiveBlock | LeafDirectiveBlock) => boolean
  toHtml: (block: DirectiveBlock | LeafDirectiveBlock) => Element | ElementContent[]
  fromHtml: (element: Element) => DirectiveBlock | LeafDirectiveBlock | undefined
}

export interface MarkdownState {
  all: (node: MdastNodes) => ElementContent[]
}
export interface HtmlState {
  all: (node: HastNodes) => RootContent[]
  toFlow: (nodes: RootContent[]) => ContainerDirective['children']
}

export interface ConversionRule {
  name: string
  syntax?: MicromarkExtension
  fromMarkdown?: FromMarkdownExtension
  toMarkdown?: ToMarkdownOptions
  toHast?: (node: MdastNodes, state: MarkdownState) => Element | ElementContent[] | undefined
  fromHast?: (element: Element, state: HtmlState) => MdastNodes | MdastNodes[] | undefined
  tagNames?: readonly string[]
  nodeTypes?: readonly string[]
  kind?: 'block' | 'directive'
  blockOptions?: MarkdownBlockRuleOptions
  directiveOptions?: DirectiveBlockRuleOptions
}

export interface ConverterOptions {
  rules?: readonly ConversionRule[]
  remarkPlugins?: PluggableList
  rehypePlugins?: PluggableList
  sanitize?: Schema
}
export interface Converter {
  markdownToHtml: (markdown: string) => string
  htmlToMarkdown: (html: string) => string
}
