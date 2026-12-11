/** 一次抓取的结果，只描述"页面上有什么"，不关心怎么落盘。 */
export interface PageSnapshot {
  /** 抓取时的最终地址；跟随重定向后会与请求地址不同，相对链接要以它为基准。 */
  url: string;
  html: string;
  /**
   * 文档标题。截取片段后 html 里已经没有 <title>，靠它给文件命名；
   * 不传时调用方从 html 里找。
   */
  title?: string;
}

/**
 * 页面来源。浏览器抓取和直接 HTTP 抓取是两种实现，转换环节不该知道区别。
 */
export interface PageSource {
  capture(url: string): Promise<PageSnapshot>;
}