export {
  AUTHORS,
  COLUMNS,
  TAGS,
  getAllArticles,
  getAuthorById,
  type Author,
  type ColumnData,
  type TagData,
} from './model/contentData';
export {
  CAROUSEL_SLIDES,
  HERO_FEATURED_ARTICLE,
  SHOWCASE_ARTICLES,
  TOPICS,
  type CarouselSlide,
  type ShowcaseArticle,
  type TopicItem,
} from './model/demoData';
export {
  buildHomepagePresentation,
  toPortalArticle,
  toPortalArticles,
  toPortalTopics,
  type PortalArticleSource,
  type PortalHomepageModuleSource,
  type PortalHomepagePresentation,
  type PortalHomepageSource,
  type PortalNavigationNodeSource,
} from './model/portalContent';
