import React from 'react';
import type { PublicTopicBlock, PublicTopicLink, PublicTopicView, TopicLinkComponent } from './model/types';
import { topicBlockLabels } from './topicBlockLabels';

const PlainLink: TopicLinkComponent = ({ href, children, ...props }) => <a href={href} {...props}>{children}</a>;
interface RendererProps { topic: PublicTopicView; LinkComponent?: TopicLinkComponent; onBlockSelect?: (key: string) => void; selectedBlockKey?: string | null; headingLevel?: 1 | 2; onUnsupportedBlock?: (type: string) => void; }
interface BlockProps { block: PublicTopicBlock; Link: TopicLinkComponent; hero?: boolean; onUnsupportedBlock?: (type: string) => void; }

function TopicLinkView({ link, Link }: { link: PublicTopicLink; Link: TopicLinkComponent }) {
  const external = /^https?:\/\//.test(link.target);
  return <Link href={link.target} className="topic-link" {...(external ? { target: '_blank', rel: 'noopener noreferrer' } : {})}>{link.label}</Link>;
}
function Links({ links, Link }: { links?: PublicTopicLink[]; Link: TopicLinkComponent }) {
  return links?.length ? <div className="topic-actions">{links.map(link => <TopicLinkView key={`${link.target}:${link.label}`} link={link} Link={Link} />)}</div> : null;
}
function TopicBlockView({ block, Link, hero = false, onUnsupportedBlock }: BlockProps) {
  const Title = hero ? 'h1' : 'h2';
  if (!Object.hasOwn(topicBlockLabels, block.type)) {
    if (import.meta.env?.DEV) console.warn('[TopicRenderer] 跳过未知内容块类型：%s', block.type);
    onUnsupportedBlock?.(block.type);
    return null;
  }
  if (block.type === 'ARTICLE_LIST' && !block.articles?.length) return null;
  return <div className={`topic-block topic-block-${block.type.toLowerCase()}`} data-block-key={block.key} data-block-type={block.type} data-alignment={block.alignment?.toLowerCase() || undefined}>
    {block.eyebrow ? <p className="topic-eyebrow">{block.eyebrow}</p> : null}
    {block.type === 'HERO' && block.title ? <Title>{block.title}</Title> : block.heading ? <h2>{block.heading}</h2> : null}
    {block.description ? <p className="topic-description">{block.description}</p> : null}
    {block.imageUrl ? <img className="topic-hero-image" src={block.imageUrl} alt={block.imageAlt || ''} loading="eager" fetchPriority="high" /> : null}
    {block.type === 'RICH_TEXT' && block.bodyHtml ? <div className="article-prose topic-rich-text" dangerouslySetInnerHTML={{ __html: block.bodyHtml }} /> : null}
    {block.type === 'MEDIA' ? <div className={`topic-media-grid topic-media-${block.display?.toLowerCase() || 'grid'}`}>{block.items?.map(item => <figure key={`${item.url}:${item.caption || ''}:${item.alt || ''}`}>
      {item.kind === 'VIDEO' ? <video src={item.url || undefined} controls preload="metadata" aria-label={item.alt || item.caption || '专题视频'} /> : <img src={item.url || undefined} alt={item.alt || ''} loading="lazy" />}
      {item.caption ? <figcaption>{item.caption}</figcaption> : null}{item.link ? <TopicLinkView link={item.link} Link={Link} /> : null}
    </figure>)}</div> : null}
    {block.type === 'ARTICLE_LIST' ? <div className={`topic-article-grid topic-article-${block.layout?.toLowerCase() || 'grid'}`}>{block.articles?.map(article => <article className="topic-article-card" key={article.slug}>
      {article.coverMediaUrl ? <img src={article.coverMediaUrl} alt="" loading="lazy" /> : null}<h3><Link href={`/articles/${encodeURIComponent(article.slug)}`}>{article.title}</Link></h3>{article.summary ? <p>{article.summary}</p> : null}
    </article>)}</div> : null}
    {block.type === 'PROMOTION' ? <div className="topic-promotion-grid">{block.cards?.map(card => <div className="topic-promotion-card" key={`${card.title}:${card.imageUrl || ''}:${card.link?.target || ''}`}>
      {card.imageUrl ? <img src={card.imageUrl} alt={card.alt || ''} loading="lazy" /> : null}<h3>{card.title}</h3>{card.description ? <p>{card.description}</p> : null}{card.displayPrice ? <p className="topic-price">{card.displayPrice}</p> : null}{card.link ? <TopicLinkView link={card.link} Link={Link} /> : null}
    </div>)}</div> : null}
    <Links links={block.links} Link={Link} />
  </div>;
}
export function TopicRenderer({ topic, LinkComponent = PlainLink, onBlockSelect, selectedBlockKey, headingLevel = 1, onUnsupportedBlock }: RendererProps) {
  const width = topic.presentation?.width === 'WIDE' ? 'wide' : 'normal';
  return <div className={`topic-renderer topic-width-${width}`} data-theme={topic.presentation?.theme || 'SITE_DEFAULT'} data-width={width}>
    {topic.coverMediaUrl ? <img className="topic-cover" src={topic.coverMediaUrl} alt="" /> : null}
    {topic.sections.map(section => <section className={`topic-section topic-section-${section.layout.toLowerCase()} topic-section-background-${(section.background || 'DEFAULT').toLowerCase()}`} key={section.key}>
      {[section.primary, section.secondary].filter(Boolean).map(block => {
        const value = block!;
        const content = <TopicBlockView block={value} Link={LinkComponent} hero={headingLevel === 1 && value.type === 'HERO'} onUnsupportedBlock={onUnsupportedBlock} />;
        if (!onBlockSelect) return <React.Fragment key={value.key}>{content}</React.Fragment>;
        return <div className={`topic-block-picker ${selectedBlockKey === value.key ? 'is-selected' : ''}`} key={value.key}>
          <button type="button" className="topic-block-select" onClick={() => onBlockSelect(value.key)} aria-pressed={selectedBlockKey === value.key}>选择{topicBlockLabels[value.type] || '内容块'}</button>
          {content}
        </div>;
      })}
    </section>)}
  </div>;
}
