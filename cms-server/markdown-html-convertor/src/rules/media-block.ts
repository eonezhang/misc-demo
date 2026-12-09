import type { Element } from 'hast'
import type { ConversionRule } from '../types.js'
import { markdownBlockRule } from './block.js'
import { directiveBlockRule, element, positiveInteger } from './directive.js'

export function mediaBlockRule(): ConversionRule {
  return markdownBlockRule({
    name: 'media',
    prefix: '#media',
    fields: ['kind', 'id'],
    tagNames: ['video', 'audio'],
    validate: values => (values.kind === 'video' || values.kind === 'audio')
      && positiveInteger(values.id),
    toHtml: ({ values }) => mediaElement(values.kind, values.id),
    fromHtml: node => {
      if (node.tagName !== 'video' && node.tagName !== 'audio') return undefined
      if (node.properties['data-cms-directive'] !== undefined) return undefined
      const id = mediaId(node.properties.src)
      if (!id || hasUnsupportedAttributes(node)) return undefined
      return { values: { kind: node.tagName, id } }
    },
  })
}

export function cmsDirectiveRule(): ConversionRule[] {
  return (['video', 'audio'] as const).map(kind => directiveBlockRule({
    name: `cms-${kind}`,
    directive: kind,
    legacy: true,
    tagNames: [kind],
    validate: block => {
      const attributes = block.attributes
      return positiveInteger(attributes.id)
        && Object.keys(attributes).every(key => key === 'id' || (kind === 'video' && (key === 'poster' || key === 'cover')))
        && (attributes.poster === undefined || positiveInteger(attributes.poster))
        && (attributes.cover === undefined || positiveInteger(attributes.cover))
    },
    toHtml: ({ attributes }) => {
      const poster = attributes.poster ?? attributes.cover
      return element(kind, {
        controls: true,
        preload: 'metadata',
        src: `media://${attributes.id}`,
        ...(kind === 'video' && poster ? { poster: `media://${poster}` } : {}),
      })
    },
    fromHtml: node => {
      if (node.tagName !== kind) return undefined
      const id = mediaId(node.properties.src)
      const poster = kind === 'video' ? mediaId(node.properties.poster) : undefined
      if (!id || (node.properties.poster !== undefined && !poster) || hasUnsupportedAttributes(node, kind === 'video')) return undefined
      return {
        name: kind,
        type: 'leafDirective',
        attributes: { id, ...(poster ? { poster } : {}) },
        children: [],
      }
    },
  }))
}

export function mediaImageRule(): ConversionRule {
  return {
    name: 'media-image',
    tagNames: ['img'],
    fromHast: node => {
      if (node.tagName !== 'img') return undefined
      const id = mediaId(node.properties.src)
      if (!id || hasUnsupportedImageAttributes(node)) return undefined
      return {
        type: 'image',
        url: `media://${id}`,
        alt: stringProperty(node.properties.alt) ?? '',
        title: stringProperty(node.properties.title),
      }
    },
  }
}

function mediaElement(kind: string, id: string): Element {
  return element(kind, {
    controls: true,
    preload: 'metadata',
    src: `media://${id}`,
  })
}

function hasUnsupportedAttributes(node: Element, poster = false): boolean {
  const allowed = new Set(['controls', 'preload', 'src', ...(poster ? ['poster'] : [])])
  return Object.keys(node.properties).some(key => !allowed.has(key))
}

function hasUnsupportedImageAttributes(node: Element): boolean {
  const allowed = new Set(['alt', 'src', 'title'])
  return Object.keys(node.properties).some(key => !allowed.has(key))
}

export function mediaId(value: unknown): string | undefined {
  if (typeof value !== 'string') return undefined
  return /^media:\/\/([1-9][0-9]*)$/.exec(value)?.[1]
}

function stringProperty(value: unknown): string | undefined {
  return typeof value === 'string' ? value : undefined
}
