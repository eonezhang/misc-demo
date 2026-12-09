import { describe, expect, it } from 'vitest'
import {
  createConverter,
  cmsDirectiveRule,
  directiveBlockRule,
  markdownBlockRule,
  mediaBlockRule,
} from '../src/index.js'

import type { ConversionRule, Element } from '../src/index.js'

const converter = createConverter()

describe('CommonMark and GFM', () => {
  it('converts common Markdown to safe HTML', () => {
    const html = converter.markdownToHtml([
      '# Heading',
      '',
      'A **bold** and *emphasized* [link](https://example.com).',
      '',
      '![cover](https://example.com/cover.png "Cover")',
      '',
      '- one',
      '- two',
      '',
      '> quote',
      '',
      '```ts',
      'const value = 1',
      '```',
      '',
      '| Name | Value |',
      '| ---- | ----- |',
      '| A    | 1     |',
    ].join('\n'))

    expect(html).toContain('<h1>Heading</h1>')
    expect(html).toContain('<strong>bold</strong>')
    expect(html).toContain('<em>emphasized</em>')
    expect(html).toContain('<a href="https://example.com">link</a>')
    expect(html).toContain('<img src="https://example.com/cover.png" alt="cover" title="Cover">')
    expect(html).toContain('<ul>')
    expect(html).toContain('<blockquote>')
    expect(html).toContain('<code class="language-ts">const value = 1\n</code>')
    expect(html).toContain('<table>')
    expect(html).toContain('<td>A</td>')
  })

  it.each([
    ['heading', '<h1>Heading</h1>', '# Heading'],
    ['emphasis', '<p><strong>bold</strong> and <em>emphasized</em></p>', '**bold** and *emphasized*'],
    ['link', '<p><a href="https://example.com">link</a></p>', '[link](https://example.com)'],
    ['image', '<p><img src="https://example.com/cover.png" alt="cover"></p>', '![cover](https://example.com/cover.png)'],
    ['list', '<ul>\n<li>one</li>\n<li>two</li>\n</ul>', '- one\n- two'],
    ['quote', '<blockquote>\n<p>quote</p>\n</blockquote>', '> quote'],
    ['code', '<pre><code class="language-ts">const value = 1\n</code></pre>', '```ts\nconst value = 1\n```'],
    ['table', '<table>\n<thead>\n<tr>\n<th>Name</th>\n<th>Value</th>\n</tr>\n</thead>\n<tbody>\n<tr>\n<td>A</td>\n<td>1</td>\n</tr>\n</tbody>\n</table>', '| Name | Value |\n| ---- | ----- |\n| A    | 1     |'],
  ])('converts %s HTML back to Markdown', (_name, html, markdown) => {
    expect(converter.htmlToMarkdown(html)).toBe(markdown)
  })
})

describe('media blocks', () => {
  it('round-trips video and audio', () => {
    const media = createConverter({ rules: [mediaBlockRule()] })
    for (const kind of ['video', 'audio'] as const) {
      const markdown = `#media:${kind}:1234`
      const html = `<${kind} controls preload="metadata" src="media://1234"></${kind}>`
      expect(media.markdownToHtml(markdown)).toBe(html)
      expect(media.htmlToMarkdown(html)).toBe(markdown)
      expect(media.htmlToMarkdown(media.markdownToHtml(markdown))).toBe(markdown)
    }
  })

  it.each([
    '#media:video:',
    '#media:video:abc',
    '#media:video:0',
    '#media:video:-1',
    '#media:video:1234 trailing',
    '#media:image:1234',
    '#media:video:1:2',
  ])('keeps invalid media syntax as plain Markdown: %s', (markdown) => {
    const media = createConverter({ rules: [mediaBlockRule()] })
    expect(media.markdownToHtml(markdown)).toBe(`<p>${markdown}</p>`)
  })

  it('does not parse headings, inline code or fenced code as media', () => {
    const media = createConverter({ rules: [mediaBlockRule()] })
    expect(media.markdownToHtml('# Heading')).toBe('<h1>Heading</h1>')
    expect(media.markdownToHtml('before #media:video:1234')).toBe('<p>before #media:video:1234</p>')
    expect(media.markdownToHtml('`#media:video:1234`')).toBe('<p><code>#media:video:1234</code></p>')
    expect(media.markdownToHtml('```\n#media:video:1234\n```')).toBe('<pre><code>#media:video:1234\n</code></pre>')
  })

  it('treats micromark whitespace codes as invalid field content', () => {
    const media = createConverter({ rules: [mediaBlockRule()] })
    expect(media.markdownToHtml('#media:video:123\tx')).toBe('<p>#media:video:123\tx</p>')
    expect(createConverter({ rules: cmsDirectiveRule() }).markdownToHtml(':::video{123\tposter=456}:::'))
      .toBe('<p>:::video{123\tposter=456}:::</p>')
  })

  it('rejects extra attributes on CMS media', () => {
    const media = createConverter({ rules: cmsDirectiveRule() })
    expect(media.htmlToMarkdown('<video src="media://123" loop autoplay></video>'))
      .not.toBe(':::video{123}:::')
  })

  it('does not pretend extra HTML attributes are lossless', () => {
    const media = createConverter({ rules: [mediaBlockRule()] })
    expect(media.htmlToMarkdown('<video src="media://123" loop></video>')).not.toBe('#media:video:123')
  })

  it('keeps media image title and alt text', () => {
    expect(converter.htmlToMarkdown('<img src="media://123" alt="Cover" title="Hero">'))
      .toBe('![Cover](media://123 "Hero")')
    expect(converter.markdownToHtml('![Cover](media://123 "Hero")'))
      .toBe('<p><img src="media://123" alt="Cover" title="Hero"></p>')
  })
})

describe('custom rules', () => {
  it('adds a single-line block without changing the converter core', () => {
    const custom = createConverter({
      rules: [markdownBlockRule({
        name: 'callout',
        prefix: '@callout',
        fields: ['tone', 'id'],
        tagNames: ['aside'],
        validate: values => ['info', 'warning'].includes(values.tone) && /^\d+$/.test(values.id),
        toHtml: ({ values }) => ({
          type: 'element',
          tagName: 'aside',
          properties: { className: [`callout-${values.tone}`], dataId: values.id },
          children: [],
        }),
        fromHtml: element => {
          if (element.tagName !== 'aside' || typeof element.properties.dataId !== 'string') return undefined
          return { values: { tone: 'info', id: element.properties.dataId } }
        },
      })],
      sanitize: { tagNames: ['aside'], attributes: { aside: ['className', 'dataId'] } },
    })

    expect(custom.markdownToHtml('@callout:info:42')).toBe('<aside class="callout-info" data-id="42"></aside>')
    expect(custom.markdownToHtml('@callout:other:42')).toBe('<p>@callout:other:42</p>')
    expect(custom.htmlToMarkdown('<aside data-id="42"></aside>')).toBe('@callout:info:42')
  })

  it('keeps same-marker block rules and snapshots rule configuration', () => {
    const first = markdownBlockRule({
      name: 'first',
      prefix: '@first',
      fields: ['id'],
      tagNames: ['aside'],
      toHtml: () => ({ type: 'element', tagName: 'aside', properties: { className: ['first'] }, children: [] }),
      fromHtml: element => element.tagName === 'aside' ? { values: { id: '1' } } : undefined,
    })
    const second = markdownBlockRule({
      name: 'second',
      prefix: '@second',
      fields: ['id'],
      tagNames: ['section'],
      toHtml: ({ values }) => ({ type: 'element', tagName: 'section', properties: { className: ['second'], dataId: values.id }, children: [] }),
      fromHtml: element => ({ values: { id: String(element.properties.dataId) } }),
    })
    const fields = [...second.blockOptions!.fields]
    const custom = createConverter({
      rules: [first, second],
      sanitize: { tagNames: ['aside', 'section'], attributes: { '*': ['className'], section: ['className', 'dataId'] } },
    })
    expect(() => { second.blockOptions!.prefix = '@changed' }).toThrow(TypeError)
    fields[0] = 'changed'
    expect(custom.markdownToHtml('@first:1')).toBe('<aside class="first"></aside>')
    expect(custom.markdownToHtml('@second:2')).toBe('<section class="second" data-id="2"></section>')
    expect(custom.htmlToMarkdown('<section data-id="2"></section>')).toBe('@second:2')
  })

  it('supports block rules with different initial markers', () => {
    const at = markdownBlockRule({
      name: 'at-block',
      prefix: '@at',
      fields: ['id'],
      tagNames: ['aside'],
      toHtml: () => ({ type: 'element', tagName: 'aside', properties: {}, children: [] }),
      fromHtml: () => undefined,
    })
    const bang = markdownBlockRule({
      name: 'bang-block',
      prefix: '!bang',
      fields: ['id'],
      tagNames: ['section'],
      toHtml: () => ({ type: 'element', tagName: 'section', properties: {}, children: [] }),
      fromHtml: () => undefined,
    })
    const custom = createConverter({
      rules: [at, bang],
      sanitize: { tagNames: ['aside', 'section'] },
    })

    expect(custom.markdownToHtml('@at:1')).toBe('<aside></aside>')
    expect(custom.markdownToHtml('!bang:2')).toBe('<section></section>')
  })

  it('does not retain content when a renderer reuses an element', () => {
    const shared: Element = { type: 'element', tagName: 'aside', properties: {}, children: [] }
    const rule = directiveBlockRule({
      name: 'shared',
      directive: 'shared',
      tagNames: ['aside'],
      toHtml: () => shared,
      fromHtml: () => undefined,
    })
    const custom = createConverter({ rules: [rule], sanitize: { tagNames: ['aside'] } })
    expect(custom.markdownToHtml(':::shared\nfirst\n:::')).toBe('<aside><p>first</p></aside>')
    expect(custom.markdownToHtml('::shared')).toBe('<aside></aside>')
  })

  it('renders array results with their own children', () => {
    const rule = directiveBlockRule({
      name: 'array',
      directive: 'array',
      tagNames: ['aside'],
      toHtml: () => [{ type: 'element', tagName: 'aside', properties: {}, children: [{ type: 'text', value: 'fixed' }] }],
      fromHtml: () => undefined,
    })
    expect(createConverter({ rules: [rule], sanitize: { tagNames: ['aside'] } })
      .markdownToHtml(':::array\ncontent\n:::')).toBe('<aside>fixed</aside>')
  })

  it('snapshots low-level rules and nested sanitize configuration', () => {
    const lowLevel: ConversionRule = {
      name: 'emphasis',
      nodeTypes: ['emphasis'],
      toHast: () => ({ type: 'element', tagName: 'strong', properties: {}, children: [{ type: 'text', value: 'first' }] }),
    }
    const protocols = ['https']
    const custom = createConverter({ rules: [lowLevel], sanitize: { protocols: { href: protocols } } })
    Object.assign(lowLevel, {
      toHast: () => ({ type: 'element', tagName: 'em', properties: {}, children: [{ type: 'text', value: 'mutated' }] }),
    })
    protocols.push('javascript')
    expect(custom.markdownToHtml('*text*')).toBe('<p><strong>first</strong></p>')
    expect(custom.markdownToHtml('<a href="javascript:alert(1)">bad</a>')).not.toContain('javascript:')
  })

  it('supports standard leaf and container directives', () => {
    const rule = directiveBlockRule({
      name: 'notice',
      directive: 'notice',
      tagNames: ['aside'],
      validate: block => block.attributes.tone === 'info',
      toHtml: () => ({
        type: 'element',
        tagName: 'aside',
        properties: { className: ['notice'] },
        children: [],
      }),
      fromHtml: () => ({
        name: 'notice',
        attributes: { tone: 'info' },
        children: [{ type: 'paragraph', children: [{ type: 'text', value: 'content' }] }],
      }),
    })
    const custom = createConverter({
      rules: [rule],
      sanitize: { tagNames: ['aside'], attributes: { aside: ['className'] } },
    })
    expect(custom.markdownToHtml('::notice{tone=info}')).toBe('<aside class="notice"></aside>')
    expect(custom.markdownToHtml(':::notice{tone=info}\ncontent\n:::'))
      .toBe('<aside class="notice"><p>content</p></aside>')
    expect(custom.htmlToMarkdown('<aside class="notice">content</aside>'))
      .toBe(':::notice{tone="info"}\ncontent\n:::')
    expect(custom.markdownToHtml('::notice{tone=other}')).toBe('::notice{tone=other}')
  })
})

describe('validation and sanitization', () => {
  it('removes unsafe HTML, event attributes and dangerous URLs', () => {
    const html = converter.markdownToHtml([
      '<script>alert(1)</script>',
      '<iframe src="https://example.com"></iframe>',
      '<img src="x" onerror="alert(1)">',
      '<a href="javascript:alert(1)">bad</a>',
    ].join('\n'))
    expect(html).not.toMatch(/script|iframe|onerror|javascript:/i)
    expect(html).toContain('<img src="x">')
  })

  it('sanitizes custom rule renderers too', () => {
    const rule = directiveBlockRule({
      name: 'unsafe',
      directive: 'unsafe',
      tagNames: ['script'],
      toHtml: () => ({ type: 'element', tagName: 'script', properties: {}, children: [{ type: 'text', value: 'alert(1)' }] }),
      fromHtml: () => undefined,
    })
    expect(createConverter({ rules: [rule] }).markdownToHtml('::unsafe')).not.toContain('script')
  })

  it('extends URL protocols without removing default safe protocols', () => {
    const custom = createConverter({ sanitize: { protocols: { href: ['custom'] } } })

    expect(custom.markdownToHtml('[safe](https://example.com)'))
      .toBe('<p><a href="https://example.com">safe</a></p>')
    expect(custom.markdownToHtml('[custom](custom:resource)'))
      .toBe('<p><a href="custom:resource">custom</a></p>')
    expect(custom.markdownToHtml('[unsafe](javascript:alert(1))'))
      .toBe('<p><a>unsafe</a></p>')
  })

  it.each([
    ['syntax', 'bad'],
    ['fromMarkdown', null],
    ['toMarkdown', []],
    ['toHast', 'bad'],
    ['fromHast', 42],
    ['tagNames', []],
    ['tagNames', ['Bad Tag']],
    ['nodeTypes', []],
    ['nodeTypes', ['']],
  ])('rejects invalid low-level rule field %s at creation', (field, value) => {
    expect(() => createConverter({
      rules: [{ name: 'broken', [field]: value } as never],
    })).toThrow(TypeError)
  })

  it('rejects invalid input and conflicting rules at creation', () => {
    expect(() => converter.markdownToHtml(undefined as unknown as string)).toThrow(TypeError)
    expect(() => converter.htmlToMarkdown(42 as unknown as string)).toThrow(TypeError)
    expect(() => markdownBlockRule({ name: 'Bad' } as never)).toThrow(TypeError)
    expect(() => createConverter({ rules: [mediaBlockRule(), mediaBlockRule()] })).toThrow(/Duplicate|invalid/)
    expect(() => createConverter({ rules: [...cmsDirectiveRule(), ...cmsDirectiveRule()] })).toThrow(/Duplicate|invalid/)
    expect(() => createConverter({ rules: [{ name: 'broken', kind: 'block' }] })).toThrow(TypeError)
    expect(() => createConverter({ rules: [{ name: 'broken', kind: 'directive' }] })).toThrow(TypeError)
    expect(() => createConverter({ rules: [{} as never] })).toThrow(TypeError)
  })
})
