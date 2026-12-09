import type { Nodes as HastNodes, Parents as HastParents } from 'hast'
import type { Handler as ToHastHandler, Options as ToHastOptions } from 'mdast-util-to-hast'
import { defaultHandlers } from 'hast-util-to-mdast'
import type { Handle as ToMdastHandler, Options as ToMdastOptions } from 'hast-util-to-mdast'
import type { ConversionRule } from './types.js'

export function markdownHandlers(rules: readonly ConversionRule[], source = ''): ToHastOptions['handlers'] {
  const handlers: Record<string, ToHastHandler> = {}
  for (const rule of rules) {
    if (!rule.toHast) continue
    for (const type of rule.nodeTypes ?? [rule.name]) {
      handlers[type] = (state, node) => {
        const result = rule.toHast?.(node, { all: current => state.all(current) })
        if (result !== undefined) return result as ReturnType<ToHastHandler>
        if (node.position?.start.offset !== undefined && node.position.end.offset !== undefined) {
          return { type: 'text', value: source.slice(node.position.start.offset, node.position.end.offset) }
        }
        if ('children' in node) return state.all(node)
        if ('value' in node && typeof node.value === 'string') return { type: 'text', value: node.value }
        return undefined
      }
    }
  }
  return handlers
}

export function htmlHandlers(rules: readonly ConversionRule[]): ToMdastOptions['handlers'] {
  const defaults = defaultHandlers as Record<string, ToMdastHandler | undefined>
  const grouped = new Map<string, ConversionRule[]>()
  for (const rule of rules) {
    for (const tag of rule.tagNames ?? []) {
      const group = grouped.get(tag) ?? []
      group.push(rule)
      grouped.set(tag, group)
    }
  }
  const handlers: Record<string, ToMdastHandler> = {}
  for (const [tag, group] of grouped) {
    handlers[tag] = (state, element, parent) => {
      for (const rule of group) {
        const result = rule.fromHast?.(element, {
          all: (node: HastNodes) => state.all(node as HastParents),
          toFlow: nodes => state.toFlow(nodes as never),
        })
        if (result !== undefined) return result
      }
      return defaults[tag]?.(state, element, parent) ?? state.all(element)
    }
  }
  return handlers
}
