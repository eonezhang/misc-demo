import { describe, expect, it } from 'vitest'
import { createConverter, cmsDirectiveRule, mediaBlockRule } from '../src/index.js'

describe('public converter smoke tests', () => {
  it('converts media in both directions', () => {
    const converter = createConverter({ rules: [mediaBlockRule()] })
    expect(converter.markdownToHtml('#media:video:1234'))
      .toBe('<video controls preload="metadata" src="media://1234"></video>')
    expect(converter.markdownToHtml('#media:audio:1234'))
      .toBe('<audio controls preload="metadata" src="media://1234"></audio>')
    expect(converter.htmlToMarkdown('<video src="media://1234"></video>')).toBe('#media:video:1234')
    expect(converter.htmlToMarkdown('<audio controls preload="metadata" src="media://1234"></audio>'))
      .toBe('#media:audio:1234')
  })

  it('supports the legacy CMS directive and keeps unknown directives as text', () => {
    const converter = createConverter({ rules: cmsDirectiveRule() })
    expect(converter.markdownToHtml(':::video{123}:::'))
      .toBe('<video controls preload="metadata" src="media://123"></video>')
    expect(converter.markdownToHtml(':::video{123 poster=456}:::'))
      .toBe('<video controls preload="metadata" src="media://123" poster="media://456"></video>')
    expect(converter.markdownToHtml(':::unknown\ntext\n:::')).toBe(':::unknown\ntext\n:::')
    expect(converter.htmlToMarkdown('<video src="media://123" poster="media://456"></video>'))
      .toBe(':::video{123 poster=456}:::')
  })

  it('does not enable legacy CMS syntax for ordinary directive rules', () => {
    const [video] = cmsDirectiveRule()
    const converter = createConverter({ rules: [{ ...video, directiveOptions: { ...video.directiveOptions!, legacy: false } }] })
    expect(converter.markdownToHtml(':::video{123}:::')).toBe('<p>:::video{123}:::</p>')
  })
})
