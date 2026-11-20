/* 知间 CMS 多语言（i18n）模块 —— 前台与后台共用
 * 支持：简体中文 zh / 日本語 ja / English en
 * 策略：字典映射中文原文 → 目标语言；扫描文本节点与常用属性；
 *      用 MutationObserver 自动处理 JS 动态渲染的内容；localStorage 持久化。
 */
(function (window, document) {
  'use strict';

  var LANG_KEY = 'zhijian-lang';
  var LANGS = [
    { id: 'zh', label: '中文', short: '中' },
    { id: 'ja', label: '日本語', short: '日' },
    { id: 'en', label: 'English', short: 'EN' }
  ];

  // 字典：中文原文 → [日文, 英文]。品牌名「知间」保持原样。
  var D = {
    /* ---- 通用 / 导航 ---- */
    '跳到主要内容': ['メインコンテンツへ', 'Skip to main content'],
    '首页': ['ホーム', 'Home'],
    '栏目': ['コラム', 'Columns'],
    '分类': ['カテゴリ', 'Categories'],
    '标签': ['タグ', 'Tags'],
    '归档': ['アーカイブ', 'Archive'],
    '我的': ['マイページ', 'Account'],
    '登录': ['ログイン', 'Sign in'],
    '免费注册': ['無料登録', 'Sign up free'],
    '搜索文章': ['記事を検索', 'Search articles'],
    '搜索': ['検索', 'Search'],
    '栏目浏览': ['コラムを見る', 'Browse columns'],
    '主题分类': ['テーマ別', 'Topics'],
    '标签聚合': ['タグ一覧', 'All tags'],
    '文章归档': ['記事アーカイブ', 'Article archive'],
    '邮件订阅': ['メール購読', 'Newsletter'],
    '站点地图': ['サイトマップ', 'Sitemap'],
    '关于知间': ['知間について', 'About Zhijian'],
    '联系我们': ['お問い合わせ', 'Contact us'],
    '个人中心': ['マイページ', 'My account'],
    '当前显示：': ['表示設定：', 'Current display:'],
    '跟随系统': ['システムに合わせる', 'Follow system'],
    '· 可通过顶部按钮切换深浅色': ['· 上部のボタンでテーマを切り替えられます', '· Switch theme with the top button'],
    '浅色': ['ライト', 'Light'],
    '深色': ['ダーク', 'Dark'],
    '订阅': ['購読', 'Subscribe'],
    '联系': ['お問い合わせ', 'Contact'],
    '注册': ['登録', 'Sign up'],
    '关于': ['概要', 'About'],
    '返回首页': ['ホームに戻る', 'Back to home'],
    '浏览栏目': ['コラムを見る', 'Browse columns'],
    '查看分类': ['カテゴリを見る', 'View categories'],
    '看更多': ['もっと見る', 'See more'],
    '全部 →': ['すべて →', 'View all →'],
    '全部': ['すべて', 'All'],

    /* ---- 首页 ---- */
    '今天值得读一点': ['今日も少し読みませんか', 'Worth reading today'],
    '发现新内容，': ['新しい発見と、', 'Discover new stories,'],
    '也找回阅读的轻松。': ['読む楽しさを取り戻す。', 'rediscover the joy of reading.'],
    '从新鲜观点到生活灵感，为你整理值得花时间的文章。无需注册，就可以从感兴趣的栏目开始逛。': ['新しい視点から暮らしのヒントまで、時間をかける価値のある記事をまとめました。登録せずに気になるコラムから読めます。', 'From fresh ideas to everyday inspiration, we gather stories worth your time. No sign-up needed—start with a column you like.'],
    '开始浏览栏目': ['コラムを探す', 'Browse columns'],
    '看看最新内容': ['最新記事を見る', 'See latest'],
    '个精选栏目': ['厳選コラム', 'featured columns'],
    '篇持续更新': ['記事を更新中', 'stories and counting'],
    '编辑精选': ['編集部のおすすめ', "Editor's picks"],
    '轮播精选': ['おすすめスライド', 'Featured slides'],
    '阅读方法': ['読書法', 'Reading'],
    '城市漫游': ['街歩き', 'City'],
    '生活方式': ['ライフスタイル', 'Lifestyle'],
    '科技观察': ['テック観察', 'Tech'],
    '文化现场': ['文化シーン', 'Culture'],
    '暂停播放': ['一時停止', 'Pause'],
    '从这里开始逛': ['ここから見始める', 'Start here'],
    '查看全部分类': ['すべてのカテゴリ', 'View all categories'],
    '新工具与新想法': ['新しい道具とアイデア', 'New tools & ideas'],
    '展览、书籍与城市': ['展覧会、本、そして街', 'Exhibitions, books & cities'],
    '把日子过得舒展': ['暮らしをゆったりと', 'Live more openly'],
    '发现附近的新鲜': ['身近な新しい発見', 'Find what is near'],
    '最新内容': ['最新記事', 'Latest'],
    '图文': ['画像付き', 'With images'],
    '纯文字': ['テキストのみ', 'Text only'],
    '排序': ['並び替え', 'Sort'],
    '最新发布': ['新着順', 'Newest'],
    '热度优先': ['人気順', 'Most popular'],
    '每页显示': ['表示件数', 'Per page'],
    '2 条': ['2 件', '2 items'],
    '3 条': ['3 件', '3 items'],
    '6 条': ['6 件', '6 items'],
    '收藏你喜欢的内容': ['好きな記事を保存', 'Save what you love'],
    '登录后可以保存文章、跟进专题，下次接着读。': ['ログインすると記事の保存やフォローができ、続きから読めます。', 'Sign in to save stories, follow topics, and pick up where you left off.'],
    '登录并收藏': ['ログインして保存', 'Sign in & save'],
    '本周热门': ['今週の人気', 'Trending this week'],
    '阅读提示': ['読書のヒント', 'Reading tip'],
    '在“图文”和“纯文字”之间切换，列表的筛选和排序会保留。': ['「画像付き」と「テキストのみ」を切り替えても、絞り込みと並び替えは保持されます。', 'Switch between illustrated and text-only views; filters and sorting stay put.'],
    '按栏目浏览': ['コラムから探す', 'Browse by column'],
    '从稳定的内容栏目进入，找到你习惯阅读的主题。': ['固定されたコラムから、いつも読むテーマを見つけましょう。', 'Enter through stable columns and find the topics you love.'],
    '128 篇文章': ['128 記事', '128 articles'],
    '96 篇文章': ['96 記事', '96 articles'],
    '214 篇文章': ['214 記事', '214 articles'],
    '87 篇文章': ['87 記事', '87 articles'],
    '解读新工具、新趋势与它们对普通人的影响。': ['新しい道具や潮流と、それらが暮らしに与える影響を読み解きます。', 'Making sense of new tools, trends and how they affect everyday life.'],
    '从展览、书籍到城市空间，记录正在发生的文化。': ['展覧会から本、都市空間まで、いま起きている文化を記録します。', 'From exhibitions and books to city spaces—culture as it happens.'],
    '实用而不焦虑的生活灵感，给日常一点余地。': ['実用的で肩ひじ張らない暮らしのヒントを。日常に余白を。', 'Practical, calm inspiration for everyday living.'],
    '重新认识附近的街道、店铺和城市细节。': ['身近な通りや店、街の細部を見つめ直します。', 'Rediscover nearby streets, shops and city details.'],
    '栏目内容': ['コラムの記事', 'Column stories'],
    '全部栏目': ['すべてのコラム', 'All columns'],
    '关于日常、阅读、时间与城市生活的内容集合。': ['日常、読書、時間、都市生活に関する記事の集まりです。', 'A collection about daily life, reading, time and the city.'],
    '慢生活': ['スローライフ', 'Slow living'],
    '阅读': ['読書', 'Reading'],
    '城市': ['街', 'City'],
    '数字生活': ['デジタル生活', 'Digital life'],
    '分类文章': ['カテゴリ記事', 'Category stories'],
    '展示全部分类文章': ['すべてのカテゴリ記事を表示', 'Showing all category stories'],

    /* ---- 登录 / 注册 / 找回 ---- */
    '欢迎回来。': ['おかえりなさい。', 'Welcome back.'],
    '继续你的阅读。': ['続きを読みましょう。', 'Continue your reading.'],
    '登录后可收藏文章、关注栏目，并在下次访问时快速找到上次读到的位置。': ['ログインすると記事の保存、コラムのフォロー、続きの位置の記録ができます。', 'Sign in to save stories, follow columns and find your last read position.'],
    '个人收藏': ['マイ收藏', 'My favourites'],
    '阅读进度': ['読書の進捗', 'Reading progress'],
    '栏目关注': ['フォロー中', 'Following'],
    '登录账号': ['アカウントにログイン', 'Sign in'],
    '使用手机号或邮箱登录': ['電話番号またはメールでログイン', 'Sign in with phone or email'],
    '手机号或邮箱': ['電話番号またはメール', 'Phone or email'],
    '密码': ['パスワード', 'Password'],
    '忘记密码？': ['パスワードを忘れた？', 'Forgot password?'],
    '显示': ['表示', 'Show'],
    '记住登录状态': ['ログイン状態を保持', 'Keep me signed in'],
    '其他登录方式': ['他のログイン方法', 'Other sign-in options'],
    '微信登录': ['WeChat でログイン', 'Sign in with WeChat'],
    'QQ 登录': ['QQ でログイン', 'Sign in with QQ'],
    '还没有账号？': ['アカウントをお持ちでない？', 'No account yet?'],
    '从今天起，': ['今日から、', 'Starting today,'],
    '读得更合心意。': ['自分の好みに合う読書を。', 'read what suits you.'],
    '创建账号，收藏你喜欢的文章，关注感兴趣的栏目，让每一次浏览都有迹可循。': ['アカウントを作成して、好きな記事を保存し、気になるコラムをフォローしましょう。', 'Create an account to save stories, follow topics and keep track of your reading.'],
    '专属收藏夹': ['専用の保存フォルダ', 'Your own collection'],
    '个性化推荐': ['パーソナルなおすすめ', 'Personal picks'],
    '持续阅读': ['続けて読む', 'Keep reading'],
    '创建账号': ['アカウントを作成', 'Create account'],
    '只需几步，便可开始你的阅读旅程': ['あと数ステップで読書の旅が始まります', 'A few steps to begin your reading journey'],
    '验证码': ['認証コード', 'Verification code'],
    '获取验证码': ['コードを取得', 'Get code'],
    '演示环境：任意 4 位数字均可': ['デモ環境：任意の4桁でOK', 'Demo: any 4-digit code works'],
    '设置密码': ['パスワードを設定', 'Set password'],
    '至少 8 位，包含字母和数字': ['8文字以上、英字と数字を含む', 'At least 8 chars with letters and numbers'],
    '确认密码': ['パスワードを確認', 'Confirm password'],
    '我已阅读并同意': ['読んで同意しました：', 'I have read and agree to the '],
    '用户协议': ['利用規約', 'Terms of Service'],
    '和': ['と', 'and'],
    '隐私政策': ['プライバシーポリシー', 'Privacy Policy'],
    '已有账号？': ['すでにアカウントをお持ち？', 'Already have an account?'],
    '去登录': ['ログインへ', 'Go to sign in'],
    '别担心，': ['ご心配なく、', "Don't worry,"],
    '三步找回阅读。': ['3ステップで読書を取り戻します。', 'Three steps to get back to reading.'],
    '验证你的手机号或邮箱，设置新密码后即可继续收藏和阅读。': ['電話番号またはメールを確認し、新しいパスワードを設定すれば、また保存・読書ができます。', 'Verify your phone or email, set a new password and keep saving and reading.'],
    '填写注册账号': ['登録アカウントを入力', 'Enter your account'],
    '输入验证码': ['認証コードを入力', 'Enter the code'],
    '设置新密码': ['新しいパスワードを設定', 'Set a new password'],
    '重置密码': ['パスワードを再設定', 'Reset password'],
    '我们会向你的账号发送验证码': ['アカウントに認証コードを送信します', "We'll send a code to your account"],
    '新密码': ['新しいパスワード', 'New password'],
    '确认新密码': ['新しいパスワードを確認', 'Confirm new password'],
    '确认重置': ['再設定を確定', 'Confirm reset'],
    '想起密码了？': ['パスワードを思い出した？', 'Remembered your password?'],

    /* ---- 文章详情 / 搜索 ---- */
    '正文': ['本文', 'Body'],
    '文章标题': ['記事タイトル', 'Article title'],
    '知间编辑部': ['知間編集部', 'Zhijian Editorial'],
    '有帮助': ['役に立った', 'Helpful'],
    '收藏': ['保存', 'Save'],
    '复制链接': ['リンクをコピー', 'Copy link'],
    '← 返回分类': ['← カテゴリに戻る', '← Back to category'],
    '查看相关阅读 →': ['関連記事を見る →', 'See related →'],
    '相关阅读': ['関連記事', 'Related reading'],
    '本文目录': ['目次', 'Table of contents'],
    '读完记得收藏': ['読んだら保存しましょう', 'Save it after reading'],
    '登录后可以保存这篇文章，下次接着读。': ['ログインするとこの記事を保存し、続きから読めます。', 'Sign in to save this article and continue later.'],
    '搜索结果': ['検索結果', 'Search results'],
    '关键词“': ['キーワード「', 'Keyword “'],
    '” · 找到': ['」· 検出', '” · Found'],
    '篇相关内容': ['件の関連記事', 'related articles'],
    '搜索关键词': ['検索キーワード', 'Search keyword'],
    '全部结果': ['すべての結果', 'All results'],

    /* ---- 协议 / 隐私 / 404 / 标签 / 作者 ---- */
    '条款与政策': ['規約とポリシー', 'Terms & policies'],
    '如对本条款有疑问，可通过页面的帮助入口与我们联系。': ['本規約についてご質問は、ページのヘルプからお問い合わせください。', 'Questions? Reach us through the help link on the page.'],
    '更新日期：2026 年 11 月 16 日 · 生效日期：2026 年 11 月 16 日': ['更新日：2026年11月16日 · 施行日：2026年11月16日', 'Updated: Nov 16, 2026 · Effective: Nov 16, 2026'],
    '这条内容好像走丢了': ['このコンテンツは見つかりません', 'This story seems to be lost'],
    '页面可能已经移动、下线，或链接输入有误。你可以换个关键词搜索，也可以从下面的入口重新开始浏览。': ['ページが移動・削除されたか、リンクが誤っている可能性があります。検索するか、下のリンクから閲覧を始めましょう。', 'The page may have moved, been removed, or the link is wrong. Try searching or start again below.'],
    '所有标签': ['すべてのタグ', 'All tags'],
    '点击标签即可切换聚合内容': ['タグをクリックすると記事が切り替わります', 'Click a tag to switch stories'],
    '标签文章': ['タグの記事', 'Tagged stories'],
    '当前标签下的全部文章，支持排序与分页': ['このタグの全記事。並び替えとページングに対応', 'All stories under this tag, with sorting and paging'],
    '作者主页': ['著者ページ', 'Author page'],
    '城市与生活方式编辑': ['街と暮らしの編集者', 'City & lifestyle editor'],
    '关注作者': ['著者をフォロー', 'Follow author'],
    '篇文章': ['記事', 'articles'],
    '累计热度': ['累計人気', 'Total views'],
    '关注者': ['フォロワー', 'Followers'],
    '按发布时间或热度浏览这位作者的文章': ['投稿日時や人気順で著者の記事を読む', 'Browse this author’s stories by date or popularity'],
    '文化现场作者': ['文化シーンの著者', 'Culture author'],
    '科技观察作者': ['テック観察の著者', 'Tech author'],
    '阅读与笔记编辑': ['読書とノートの編集者', 'Reading & notes editor'],

    /* ---- 关于 / 联系 ---- */
    '把值得读的内容，留给愿意慢下来的人': ['読む価値のある内容を、ゆっくり読みたい人へ', 'Stories worth reading, for those who slow down'],
    '知间是一个面向普通用户的内容发现平台，关注阅读体验，也关注内容如何进入真实生活。': ['知間は一般ユーザー向けのコンテンツ発見プラットフォームです。読書体験と、内容が暮らしに届くことを大切にしています。', 'Zhijian is a content discovery platform for everyone, caring about reading and how stories fit real life.'],
    '从一次“读不完”开始': ['「読み切れない」ことから始まりました', 'It started with “too much to read”'],
    '我们注意到，很多人并不是不喜欢阅读，而是被过多的入口、提醒和碎片信息打断了节奏。知间希望把内容重新整理成可以安心浏览的流：栏目负责稳定入口，标签负责跨栏目连接，作者负责让内容有温度。': ['多くの人は読書が嫌いではなく、过多な入口や通知、断片的な情報にリズムを乱されていることに気づきました。知間はコラムで安定した入口を、タグで横断的なつながりを、著者で内容に温かみを与えます。', 'We noticed people don’t dislike reading—they’re interrupted by too many entries, alerts and fragments. Zhijian reorganises content into a calm flow.'],
    '在这里，访客无需注册就能浏览全部公开内容；登录只是为了收藏、阅读历史和个人偏好这些真正需要账号的功能。': ['ここでは登録せずに公開コンテンツを読めます。ログインは保存・履歴・設定など、本当にアカウントが必要な機能のためだけです。', 'Here, guests can browse everything without signing up; accounts are only for saving, history and preferences.'],
    '内容栏目': ['コンテンツコラム', 'Content columns'],
    '签约作者': ['契約著者', 'Featured authors'],
    '演示文章': ['デモ記事', 'Demo articles'],
    '对比度标准': ['コントラスト基準', 'Contrast standard'],
    '界面遵循 WCAG AA 对比度要求，支持键盘操作、深浅色主题与移动端浏览。': ['WCAG AA のコントラスト要件に準拠し、キーボード操作、ダークモード、モバイル閲覧に対応しています。', 'Follows WCAG AA contrast, keyboard access, dark mode and mobile browsing.'],
    '我们的编辑原则': ['編集の原則', 'Our editorial principles'],
    '先解决问题，再谈观点': ['まず課題を解決し、その後に意見を', 'Solve problems before opinions'],
    '每篇文章都尽量给出一个可以马上尝试的方法，而不是停留在结论。': ['記事ごとに、すぐ試せる方法を提示するよう心がけています。', 'Each story aims to give you something you can try right away.'],
    '把来源与语境写清楚': ['出典と文脈を明確に', 'Make sources and context clear'],
    '观点需要背景。我们会在正文中交代必要语境，避免断章取义。': ['意見には背景が必要です。本文で必要な文脈を説明し、引用の誤読を避けます。', 'Opinions need context. We explain the background in the body to avoid misreading.'],
    '尊重读者的时间': ['読者の時間を大切に', 'Respect your time'],
    '标题与摘要准确对应正文，不用夸张表达换取点击。': ['見出しと要約は本文と正確に対応させ、誇張でクリックを稼ぎません。', 'Headlines and summaries match the body—no clickbait.'],
    '写作者与编辑': ['執筆者と編集者', 'Writers & editors'],
    '浏览全部标签 →': ['すべてのタグを見る →', 'Browse all tags →'],
    '查看主页 →': ['ホームを見る →', 'View homepage →'],
    '有任何想法，都欢迎告诉我们': ['ご意見がありましたらお知らせください', 'We’d love to hear from you'],
    '内容纠错、合作咨询或产品反馈，都可以通过下面的方式提交。': ['内容の誤り、協業のご相談、製品のフィードバックは下記からどうぞ。', 'Corrections, partnerships or feedback—send them below.'],
    '了解知间': ['知間について', 'About Zhijian'],
    '内容反馈': ['内容のフィードバック', 'Content feedback'],
    '发现事实错误、失效链接或表述不清，请告诉我们具体文章与段落。': ['事実誤認、切れたリンク、分かりにくい表現を見つけたら、記事と箇所をお知らせください。', 'Found an error, broken link or unclear wording? Tell us the story and section.'],
    '商务合作': ['ビジネス協業', 'Business'],
    '专题共建、品牌合作与内容授权，请说明合作形式与预期时间。': ['特集の共同制作、ブランド連携、内容ライセンスは、形態と希望時期をご記入ください。', 'For collaborations and licensing, tell us the format and timing.'],
    '服务时间': ['対応時間', 'Service hours'],
    '工作日 09:00–18:00 查看反馈，通常在两个工作日内回复。': ['平日 09:00–18:00 に確認し、通常2営業日以内に返信します。', 'We check feedback weekdays 09:00–18:00 and usually reply within 2 business days.'],
    '演示原型不会真正发送邮件': ['デモ版では実際にメールは送信されません', 'Demo prototype—no real email is sent'],
    '发送反馈': ['フィードバックを送信', 'Send feedback'],
    '带星号的项目为必填': ['* の項目は必須です', 'Fields marked * are required'],
    '你的称呼 *': ['お名前 *', 'Your name *'],
    '联系邮箱 *': ['連絡先メール *', 'Contact email *'],
    '咨询类型 *': ['お問い合わせ種別 *', 'Topic *'],
    '请选择': ['選択してください', 'Please select'],
    '内容纠错': ['内容の修正', 'Content correction'],
    '产品反馈': ['製品のフィードバック', 'Product feedback'],
    '其他问题': ['その他のご質問', 'Other questions'],
    '详细内容 *': ['詳細 *', 'Details *'],
    '提交反馈': ['送信する', 'Submit feedback'],
    '常见问题': ['よくある質問', 'FAQ'],
    '为什么浏览文章不需要注册？': ['なぜ記事を読むのに登録が必要ないのですか？', 'Why can I read without signing up?'],
    '公开内容应该随时可读。账号只用于收藏、阅读历史与个人偏好，不会阻挡正常浏览。': ['公開コンテンツはいつでも読めるべきです。アカウントは保存・履歴・設定のみに使い、閲覧を妨げません。', 'Public content should always be readable. Accounts are only for saving, history and preferences.'],
    '如何修改显示主题？': ['表示テーマはどう変更しますか？', 'How do I change the theme?'],
    '点击顶部导航的太阳或月亮图标，可以选择跟随系统、浅色模式或深色模式，选择会被保存在本地。': ['上部の太陽・月アイコンから、システム連動・ライト・ダークを選べます。設定はローカルに保存されます。', 'Use the sun/moon icon in the header to pick system, light or dark. Your choice is saved locally.'],
    '文章可以转载吗？': ['記事を転載できますか？', 'Can I repost articles?'],
    '个人阅读范围内的链接分享无需额外申请。批量转载或商业使用请先通过联系页面咨询。': ['個人の読書範囲でのリンク共有は不要です。大量転載や商用はまずお問い合わせください。', 'Sharing links for personal reading is fine. For bulk or commercial use, please contact us.'],

    /* ---- 个人中心 / 归档 / 订阅 / 站点地图 ---- */
    '知间读者': ['知間の読者', 'Zhijian reader'],
    '关注': ['フォロー', 'Follow'],
    '我的收藏': ['保存した記事', 'My saved stories'],
    '阅读历史': ['読書履歴', 'Reading history'],
    '显示偏好': ['表示設定', 'Display preferences'],
    '当前为演示账号，资料保存在本地浏览器中。': ['デモアカウントです。プロフィールはブラウザに保存されます。', 'Demo account—your profile is stored locally.'],
    '这些信息只用于展示你的阅读身份': ['这些信息は読者としての表示にのみ使われます', 'This info only displays your reader identity'],
    '昵称': ['ニックネーム', 'Nickname'],
    '邮箱': ['メール', 'Email'],
    '个人简介': ['自己紹介', 'Bio'],
    '保存资料': ['プロフィールを保存', 'Save profile'],
    '在文章详情页点击“收藏”，内容会保留在这里': ['記事詳細で「保存」を押すと、ここに残ります', 'Tap “Save” on a story and it appears here'],
    '最近打开的 12 篇文章会出现在这里': ['最近開いた12件の記事がここに表示されます', 'Your 12 most recent stories appear here'],
    '主题选择会立即生效，并保存在本地': ['テーマ選択は即時反映され、ローカルに保存されます', 'Theme changes apply instantly and save locally'],
    '显示主题': ['表示テーマ', 'Display theme'],
    '当前显示偏好：跟随系统': ['現在の設定：システムに合わせる', 'Current preference: Follow system'],
    '关注的作者': ['フォロー中の著者', 'Followed authors'],
    '点击作者头像可进入其主页': ['著者のアイコンを押すと主页へ移動します', 'Tap an author’s avatar to visit their page'],
    '按年份与月份回看全部内容，找到那些值得重新读一遍的文章。': ['年と月で全記事を振り返り、もう一度読みたい記事を見つけましょう。', 'Look back by year and month to find stories worth re-reading.'],
    '时间线': ['タイムライン', 'Timeline'],
    '按发布时间或热度浏览，月份分组可点击折叠': ['投稿日や人気順で閲覧、月ごとに折りたたみ可能', 'Browse by date or popularity; months collapse on click'],
    '12 条': ['12 件', '12 items'],
    '选择你关心的栏目与接收频率，把值得读的内容定期送到邮箱。': ['気になるコラムと頻度を選び、読む価値のある内容をメールで受け取りましょう。', 'Pick columns and frequency to get worthwhile reads by email.'],
    '订阅偏好': ['購読設定', 'Subscription preferences'],
    '订阅免费，可随时修改偏好或退订。': ['購読は無料で、設定変更や解除はいつでも可能です。', 'Free to subscribe—change or cancel anytime.'],
    '订阅已生效': ['購読が有効になりました', 'Subscription is active'],
    '接收邮箱': ['受信メール', 'Delivery email'],
    '仅用于发送订阅内容，不会公开。': ['購読内容の送信のみに使用し、公開しません。', 'Used only for newsletters, never shared.'],
    '接收频率': ['受信頻度', 'Frequency'],
    '每日摘要': ['每日ダイジェスト', 'Daily digest'],
    '每个工作日一封': ['平日毎日1通', 'One each weekday'],
    '每周精选': ['毎週のおすすめ', 'Weekly picks'],
    '每周一封，推荐首选': ['毎週1通、特におすすめ', 'One a week, our top picks'],
    '每月合集': ['每月まとめ', 'Monthly roundup'],
    '每月一封深度回顾': ['毎月1通、じっくり振り返る', 'One a month, in depth'],
    '感兴趣的内容': ['興味のある内容', 'Topics of interest'],
    '至少选择一项；留空时按全站内容发送。': ['1つ以上選択してください。空欄の場合は全サイトの内容を送信します。', 'Pick at least one; leave empty for everything.'],
    '确认订阅': ['購読を確定', 'Confirm subscription'],
    '取消订阅': ['購読を解除', 'Unsubscribe'],
    '这是界面原型，偏好保存在本地浏览器中，不会真正发送邮件。': ['這是界面原型，設定はローカルに保存され、実際のメールは送信されません。', 'This is a prototype; preferences save locally and no email is sent.'],
    '订阅后会收到什么': ['購読で受け取れるもの', 'What you’ll receive'],
    '精选摘要': ['厳選ダイジェスト', 'Curated summaries'],
    '每周最值得读的文章与一句话推荐': ['今週読むべき記事と一言おすすめ', 'This week’s best reads with a one-line note'],
    '按兴趣分组': ['興味ごとに分類', 'Grouped by interest'],
    '只展示你勾选的栏目内容': ['選択したコラムの記事のみ表示', 'Only the columns you picked'],
    '随时退订': ['いつでも解除', 'Cancel anytime'],
    '一封邮件或在本页一键取消': ['メール1通または本ページでワンクリック解除', 'One email or one click here'],
    '关于隐私': ['プライバシーについて', 'About privacy'],
    '邮箱地址只用于发送你订阅的内容，不会用于广告或与第三方共享。我们遵守隐私政策中的数据处理约定。': ['メールアドレスは購読内容の送信のみに使い、広告や第三者共有はしません。プライバシーポリシーに従います。', 'Your email is only used for your subscription—no ads or sharing. See our privacy policy.'],
    '阅读隐私政策 →': ['プライバシーポリシーを読む →', 'Read privacy policy →'],
    '全站内容的一页式索引，按栏目、标签、作者与文章整理，方便快速定位。': ['サイト全体の索引を1ページに。コラム・タグ・著者・記事から素早く探せます。', 'A one-page index of the whole site, organised by column, tag, author and story.'],
    '主要页面': ['主要ページ', 'Main pages'],
    '浏览内容': ['コンテンツを見る', 'Browse content'],
    '账号与服务': ['アカウントとサービス', 'Account & services'],
    '找回密码': ['パスワードを探す', 'Find password'],
    '按标签浏览': ['タグで見る', 'Browse by tag'],
    '按作者浏览': ['著者で見る', 'Browse by author'],
    '全部文章': ['全記事', 'All stories'],
    '按发布时间排序，点击标题进入正文': ['投稿日順。タイトルを押して本文へ', 'Sorted by date. Tap a title to read'],
    '© 2026 知间内容平台 · 界面设计原型': ['© 2026 知間コンテンツプラットフォーム · UIプロトタイプ', '© 2026 Zhijian Content Platform · UI prototype'],

    /* ---- 管理后台：侧栏 / 顶栏 ---- */
    '跳到主要内容': ['メインコンテンツへ', 'Skip to main content'],
    '概览': ['概要', 'Overview'],
    '数据分析': ['データ分析', 'Analytics'],
    '媒体库': ['メディアライブラリ', 'Media library'],
    '关于我们': ['私たちについて', 'About us'],
    '工作台': ['ワークスペース', 'Workspace'],
    '内容管理': ['コンテンツ管理', 'Content'],
    '文章管理': ['記事管理', 'Articles'],
    '文章审核': ['記事審査', 'Review'],
    '新建文章': ['記事を作成', 'New article'],
    '评论管理': ['コメント管理', 'Comments'],
    '分类与标签': ['カテゴリとタグ', 'Taxonomy'],
    '用户与运营': ['ユーザーと運営', 'Users & ops'],
    '用户管理': ['ユーザー管理', 'Users'],
    '订阅者': ['購読者', 'Subscribers'],
    '系统': ['システム', 'System'],
    '系统设置': ['システム設定', 'Settings'],
    '返回前台': ['サイトへ戻る', 'Back to site'],
    '管理员': ['管理者', 'Administrator'],
    '消息通知': ['お知らせ', 'Notifications'],
    '全部已读': ['すべて既読', 'Mark all read'],
    '查看全部消息': ['すべて見る', 'View all'],
    '超级管理员': ['スーパー管理者', 'Super admin'],
    '账号设置': ['アカウント設定', 'Account settings'],
    '退出登录': ['ログアウト', 'Sign out'],
    '当前登录的账号信息': ['現在ログイン中のアカウント情報', 'Currently signed-in account'],
    '站点运营 · admin@zhijian': ['サイト運営 · admin@zhijian', 'Site operations · admin@zhijian'],
    '账号 ID': ['アカウントID', 'Account ID'],
    '最近活跃': ['最終アクティブ', 'Last active'],
    '刚刚': ['たった今', 'Just now'],
    '关闭': ['閉じる', 'Close'],

    /* ---- 后台：概览 ---- */
    '早上好，管理员 👋': ['おはようございます、管理者 👋', 'Good morning, Admin 👋'],
    '今天是 —，这里是你站点的最新动态。': ['今日は — です。サイトの最新状況です。', 'Today is —. Here’s what’s happening.'],
    '近 7 天全站阅读量': ['直近7日間の全サイト閲覧数', 'Site views over the last 7 days'],
    '查看内容': ['コンテンツを見る', 'View content'],
    '文章总数': ['記事総数', 'Total articles'],
    '本月新增': ['今月の追加', 'New this month'],
    '篇': ['記事', 'stories'],
    '总阅读量': ['総閲覧数', 'Total views'],
    '较上周同期稳步增长': ['先週比で着実に増加', 'Steady growth vs last week'],
    '待审评论': ['審査待ちコメント', 'Pending comments'],
    '条等待处理': ['件が処理待ち', 'awaiting review'],
    '本周新增': ['今週の追加', 'New this week'],
    '位读者': ['人の読者', 'readers'],
    '阅读趋势': ['閲覧推移', 'Reading trend'],
    '近 7 天全站阅读量': ['直近7日間の site 閲覧数', 'Site views over the last 7 days'],
    '阅读量': ['閲覧数', 'Views'],
    '内容分类': ['コンテンツ分類', 'Content categories'],
    '按栏目分布': ['コラム別の分布', 'By column'],
    '篇文章': ['記事', 'articles'],
    '最近文章': ['最近の記事', 'Recent articles'],
    '最新发布与编辑的内容': ['最近公開・編集された内容', 'Recently published and edited'],
    '标题': ['タイトル', 'Title'],
    '状态': ['ステータス', 'Status'],
    '阅读': ['閲覧', 'Views'],
    '更新时间': ['更新日時', 'Updated'],
    '最新动态': ['最新のアクティビティ', 'Latest activity'],
    '站点活动记录': ['サイトの活動履歴', 'Site activity log'],
    '已发布': ['公開済み', 'Published'],
    '审核中': ['審査中', 'In review'],
    '草稿': ['下書き', 'Draft'],
    '已驳回': ['差し戻し', 'Rejected'],

    /* ---- 后台：文章 / 审核 / 编辑器 ---- */
    '发布、编辑与整理你的全部内容。': ['すべてのコンテンツを公開・編集・整理します。', 'Publish, edit and organise all your content.'],
    '全选本页': ['このページをすべて選択', 'Select this page'],
    '最新更新': ['更新が新しい順', 'Recently updated'],
    '阅读最多': ['閲覧数が多い順', 'Most viewed'],
    '作者': ['著者', 'Author'],
    '操作': ['操作', 'Actions'],
    '审阅待发布内容，通过或驳回作者提交的文章。': ['公開待ちの内容を確認し、著者の投稿を承認または差し戻します。', 'Review pending content—approve or reject submissions.'],
    '待审核': ['審査待ち', 'Pending review'],
    '等待你的处理': ['あなたの対応を待っています', 'Waiting for your action'],
    '已通过': ['承認済み', 'Approved'],
    '已发布到前台': ['サイトに公開されました', 'Published to the site'],
    '需作者修改': ['著者の修正が必要', 'Needs author revision'],
    '审核通过率': ['審査通過率', 'Approval rate'],
    '通过 / 已处理': ['承認 / 処理済み', 'Approved / handled'],
    '填写内容并发布到「知间」前台。': ['内容を入力して知間のサイトに公開します。', 'Write content and publish it to Zhijian.'],
    '预览': ['プレビュー', 'Preview'],
    '发布文章': ['記事を公開', 'Publish article'],
    '摘要': ['要約', 'Summary'],
    '插入图片': ['画像を挿入', 'Insert image'],
    '支持 Markdown 图片语法': ['Markdown の画像構文に対応', 'Supports Markdown image syntax'],
    '标签': ['タグ', 'Tags'],
    '添加': ['追加', 'Add'],
    '发布设置': ['公開設定', 'Publish settings'],
    '栏目分类': ['コラム分類', 'Column'],
    '提交审核': ['審査に提出', 'Submit for review'],
    '立即发布': ['今すぐ公開', 'Publish now'],
    '存为草稿': ['下書きに保存', 'Save as draft'],
    '封面': ['カバー', 'Cover'],
    '从媒体库选择封面': ['メディアからカバーを選択', 'Choose cover from media'],
    '生活方式': ['ライフスタイル', 'Lifestyle'],
    '城市漫游': ['街歩き', 'City'],
    '文化现场': ['文化シーン', 'Culture'],
    '科技观察': ['テック観察', 'Tech'],
    '林见': ['林見', 'Lin Jian'],
    '周予': ['周予', 'Zhou Yu'],
    '陈默': ['陳黙', 'Chen Mo'],
    '沈知': ['沈知', 'Shen Zhi'],

    /* ---- 后台：媒体库 ---- */
    '用文件夹组织素材，上传、筛选并复用到文章中。': ['フォルダで素材を整理し、アップロード・絞り込み・再利用できます。', 'Organise assets in folders, upload, filter and reuse.'],
    '新建文件夹': ['フォルダを作成', 'New folder'],
    '上传媒体': ['メディアをアップロード', 'Upload media'],
    '文件夹': ['フォルダ', 'Folders'],
    '类型': ['種類', 'Type'],
    '最新上传': ['新しい順', 'Newest first'],
    '最早上传': ['古い順', 'Oldest first'],
    '名称 A–Z': ['名前 A–Z', 'Name A–Z'],
    '大小优先': ['サイズ順', 'By size'],
    '全部文件': ['すべてのファイル', 'All files'],
    '名称': ['名前', 'Name'],
    '大小': ['サイズ', 'Size'],
    '上传时间': ['投稿日時', 'Uploaded'],
    '插画': ['イラスト', 'Illustrations'],
    '缩略图': ['サムネイル', 'Thumbnails'],
    '尚未选择素材': ['素材が選択されていません', 'Nothing selected'],
    '确认选择': ['選択を確定', 'Confirm selection'],
    '从媒体库选择': ['メディアから選択', 'Choose from media'],
    '选择一张图片': ['画像を1枚選択', 'Pick an image'],

    /* ---- 后台：评论 / 分类 / 用户 / 订阅 / 分析 / 设置 ---- */
    '审核读者评论，维护友好的社区氛围。': ['読者のコメントを審査し、友好的な場を保ちます。', 'Moderate reader comments and keep the community friendly.'],
    '垃圾': ['スパム', 'Spam'],
    '组织内容结构，帮助读者更快找到感兴趣的主题。': ['コンテンツ構造を整理し、読者が興味あるテーマを素早く見つけられるようにします。', 'Organise content so readers find topics faster.'],
    '共 4 个栏目': ['全4コラム', '4 columns total'],
    '全部标签及使用次数': ['全タグと使用回数', 'All tags and usage counts'],
    '统一管理团队成员与注册用户，分配角色并配置权限。': ['团队成员と登録ユーザーを一元管理し、役割と権限を設定します。', 'Manage all users in one place and configure roles and permissions.'],
    '角色与权限': ['役割と権限', 'Roles & permissions'],
    '＋ 新增用户': ['＋ ユーザーを追加', '＋ Add user'],
    '用户列表': ['ユーザー一覧', 'User list'],
    '全部角色': ['すべての役割', 'All roles'],
    '全部状态': ['すべての状態', 'All statuses'],
    '正常': ['有効', 'Active'],
    '停用': ['停止', 'Inactive'],
    '全部类型': ['すべての種類', 'All types'],
    '团队成员': ['团队成员', 'Staff'],
    '注册用户': ['登録ユーザー', 'Members'],
    '用户': ['ユーザー', 'User'],
    '角色': ['役割', 'Role'],
    '关注领域': ['関心分野', 'Focus'],
    '关注者': ['フォロワー', 'Followers'],
    '加入时间': ['参加日', 'Joined'],
    '没有符合条件的用户，试试调整筛选条件。': ['条件に合うユーザーがいません。絞り込みを調整してください。', 'No users match. Try adjusting your filters.'],
    '选择一个角色配置权限': ['役割を選んで権限を設定', 'Select a role to configure permissions'],
    '超级管理员为内置角色，权限固定且不可删除。': ['スーパー管理者は内蔵役割で、権限は固定・削除不可です。', 'Super admin is built-in with fixed permissions and cannot be deleted.'],
    '管理邮件订阅与发送频率。': ['メール購読と送信頻度を管理します。', 'Manage email subscriptions and frequency.'],
    '订阅概览': ['購読の概要', 'Subscription overview'],
    '按兴趣主题分布': ['興味テーマ別の分布', 'By interest topic'],
    '订阅记录': ['購読履歴', 'Subscription records'],
    '兴趣主题': ['興味テーマ', 'Interest topic'],
    '发送频率': ['送信頻度', 'Frequency'],
    '订阅时间': ['購読日時', 'Subscribed'],
    '了解内容表现与读者行为。': ['コンテンツの成果と読者の行動を把握します。', 'Understand content performance and reader behaviour.'],
    '页面浏览': ['ページビュー', 'Page views'],
    '近 30 天': ['直近30日', 'Last 30 days'],
    '独立访客': ['ユニーク訪問者', 'Unique visitors'],
    '平均停留': ['平均滞在時間', 'Avg. duration'],
    '4分 32秒': ['4分32秒', '4m 32s'],
    '每篇内容': ['記事あたり', 'Per story'],
    '热门标签': ['人気タグ', 'Top tags'],
    '本月 highest': ['今月の最高', 'This month high'],
    '流量来源': ['トラフィック元', 'Traffic sources'],
    '访客如何找到你': ['訪問者がどう見つけたか', 'How visitors find you'],
    '热门文章': ['人気記事', 'Top stories'],
    '按阅读量排序': ['閲覧数順', 'Sorted by views'],
    '配置站点信息与显示偏好。': ['サイト情報と表示設定を構成します。', 'Configure site info and display preferences.'],
    '站点信息': ['サイト情報', 'Site info'],
    '站点名称': ['サイト名', 'Site name'],
    '站点描述': ['サイトの説明', 'Site description'],
    '把值得读的内容，留给愿意慢下来的人。': ['読む価値のある内容を、ゆっくり読みたい人へ。', 'Stories worth reading, for those who slow down.'],
    '联系邮箱': ['連絡先メール', 'Contact email'],
    '保存更改': ['変更を保存', 'Save changes'],
    '与前台共享同一套主题设置，切换会同步应用到两个页面。': ['サイトと共通のテーマ設定です。切り替えは両ページに反映されます。', 'Shares the same theme as the site; changes apply to both.'],
    '跟随系统': ['システムに合わせる', 'Follow system'],
    '浅色模式': ['ライトモード', 'Light mode'],
    '深色模式': ['ダークモード', 'Dark mode'],
    '内容设置': ['コンテンツ設定', 'Content settings'],
    '每页文章数': ['1ページの記事数', 'Articles per page'],
    '评论需要审核后显示': ['コメントは審査後に表示', 'Comments require approval'],
    '新评论发送邮件通知': ['新しいコメントをメールで通知', 'Email me new comments'],

    /* ---- 后台：弹窗 ---- */
    '新增用户': ['ユーザーを追加', 'Add user'],
    '填写用户信息并分配角色': ['ユーザー情報を入力し役割を割り当てます', 'Enter user details and assign roles'],
    '姓名': ['氏名', 'Name'],
    '分配角色': ['役割の割り当て', 'Assign roles'],
    '可多选，权限将合并生效': ['複数選択可。権限は統合されます', 'Multiple allowed; permissions are merged'],
    '用户类型': ['ユーザー種類', 'User type'],
    '账号状态': ['アカウント状態', 'Account status'],
    '停用后该用户将无法登录后台。': ['停止するとログインできなくなります。', 'Inactive users cannot sign in.'],
    '取消': ['キャンセル', 'Cancel'],
    '保存用户': ['ユーザーを保存', 'Save user'],
    '为该用户选择角色，可多选': ['ユーザーの役割を選択（複数可）', 'Choose roles (multiple allowed)'],
    '用户角色': ['ユーザー役割', 'User roles'],
    '至少保留一个角色。': ['至少1つの役割を保持してください。', 'Keep at least one role.'],
    '保存分配': ['割り当てを保存', 'Save assignment'],
    '新建角色': ['役割を作成', 'New role'],
    '创建角色并勾选所需权限': ['役割を作成し権限を選択', 'Create a role and pick permissions'],
    '角色名称': ['役割名', 'Role name'],
    '角色标识': ['役割ID', 'Role code'],
    '角色说明': ['役割の説明', 'Description'],
    '标识色': ['識別色', 'Colour'],
    '权限配置': ['権限設定', 'Permissions'],
    '已选 0 项': ['0件選択', '0 selected'],
    '保存后，拥有该角色的用户权限会自动更新。': ['保存すると、この役割のユーザー権限が自動更新されます。', 'Saving updates permissions for users with this role.'],
    '保存角色': ['役割を保存', 'Save role'],
    '确认删除': ['削除の確認', 'Confirm delete'],
    '此操作无法撤销。': ['この操作は取り消せません。', 'This cannot be undone.'],
    '用文件夹归类媒体素材': ['フォルダで素材を整理', 'Organise assets in folders'],
    '文件夹名称': ['フォルダ名', 'Folder name'],
    '名称不可重复，内置文件夹可编辑名称。': ['名前は重複不可。内蔵フォルダは名前変更可。', 'Names must be unique; built-in folders can be renamed.'],
    '保存文件夹': ['フォルダを保存', 'Save folder'],
    '移动素材': ['素材を移動', 'Move asset'],
    '选择目标文件夹': ['移動先フォルダを選択', 'Choose destination folder'],
    '移动后素材将出现在所选文件夹中。': ['移動後、素材は選択したフォルダに表示されます。', 'The asset will appear in the chosen folder.'],
    '确认移动': ['移動を確定', 'Confirm move'],
    '选择文件上传到指定文件夹': ['ファイルを選んでフォルダにアップロード', 'Choose files to upload into a folder'],
    '上传到文件夹': ['アップロード先', 'Upload to folder'],
    '点击选择文件，或将文件拖到这里': ['クリックして選択、またはここにドラッグ', 'Click to choose or drag files here'],
    '支持图片、矢量图、视频、文档，可一次选择多个': ['画像・ベクター・動画・文書に対応、複数選択可', 'Images, vectors, video and documents; multiple allowed'],
    '演示环境：文件仅在本次会话中保留。': ['デモ環境：ファイルはこのセッションのみ保持されます。', 'Demo: files are kept for this session only.'],
    '确认上传': ['アップロードを確定', 'Confirm upload'],
    '演示账号信息，修改资料需接入账号服务。': ['デモ情報です。編集にはアカウントサービスが必要です。', 'Demo info; editing needs an account service.'],
    '已退出登录（演示）': ['ログアウトしました（デモ）', 'Signed out (demo)'],
    '已将所有消息标记为已读': ['すべて既読にしました', 'All messages marked as read'],
    '站点设置已保存': ['サイト設定を保存しました', 'Site settings saved'],

    /* ---- 表单占位 / 杂项 ---- */
    '搜索文章、栏目或关键词': ['記事、コラム、キーワードを検索', 'Search articles, columns or keywords'],
    '搜索名称、文件名或文件夹…': ['名前、ファイル名、フォルダを検索…', 'Search name, file or folder…'],
    '搜索文章、标签…': ['記事、タグを検索…', 'Search articles, tags…'],
    '搜索姓名或邮箱…': ['氏名またはメールを検索…', 'Search name or email…'],
    '如：内容运营': ['例：コンテンツ運営', 'e.g. Content ops'],
    '英文小写，如 content-ops': ['小文字英字、例 content-ops', 'lowercase, e.g. content-ops'],
    '简要描述该角色的职责': ['役割の役責を簡単に説明', 'Briefly describe the role'],
    '如：活动海报': ['例：イベントポスター', 'e.g. Event posters'],
    '请输入用户姓名': ['氏名を入力', 'Enter a name'],
    'name@example.com': ['name@example.com', 'name@example.com'],
    'admin@zhijian': ['admin@zhijian', 'admin@zhijian'],

    /* ---- 分页 / 动态短语 ---- */
    '上一页': ['前へ', 'Previous'],
    '下一页': ['次へ', 'Next'],
    '末页': ['最後へ', 'Last'],
    '等待审核': ['審査待ち', 'Awaiting review'],
    '条评论': ['件のコメント', 'comments'],
    '位': ['人', ''],
    '人': ['人', ' people'],
    '分钟阅读': ['分で読める', 'min read'],
    '分钟': ['分', ' min'],
    '今天': ['今日', 'Today'],
    '昨天': ['昨日', 'Yesterday'],
    '周三': ['水曜日', 'Wednesday'],
    '文章': ['記事', 'articles'],
    '新读者订阅了': ['新しい読者が購読しました：', 'New subscriber: '],
    '更新了草稿': ['下書きを更新しました：', 'Updated draft: '],
    '发布于': ['公開：', 'Published: ']
  };

  // 动态数字短语：正则 → [日文模板, 英文模板]（$1 为数字/片段）
  var PATTERNS = [
    { re: /^共\s*(\d+)\s*篇$/, ja: '全$1件', en: '$1 stories' },
    { re: /^(\d+)\s*篇文章$/, ja: '$1記事', en: '$1 articles' },
    { re: /^(\d+)\s*条$/, ja: '$1件', en: '$1 items' },
    { re: /^(\d+)\s*位读者$/, ja: '$1人の読者', en: '$1 readers' },
    { re: /^(\d+)\s*条等待处理$/, ja: '$1件が処理待ち', en: '$1 awaiting review' },
    { re: /^第\s*([\d–\-]+)\s*条，共\s*(\d+)\s*条$/, ja: '$1件目 / 全$2件', en: 'Showing $1 of $2' },
    { re: /^(\d+)\s*个月?前$/, ja: '$1ヶ月前', en: '$1 month(s) ago' },
    { re: /^(\d+)\s*分钟阅读$/, ja: '$1分で読める', en: '$1 min read' },
    { re: /^(\d+)\s*条评论$/, ja: '$1件のコメント', en: '$1 comments' }
  ];

  var lang = 'zh';
  var originals = new WeakMap(); // Node/Element → 原文快照
  var observer = null;
  var switcherEl = null;

  function getLang() { return lang; }

  function lookup(zh) {
    var hit = D[zh];
    if (hit) return { ja: hit[0], en: hit[1] };
    for (var i = 0; i < PATTERNS.length; i++) {
      var m = zh.match(PATTERNS[i].re);
      if (m) return { ja: zh.replace(PATTERNS[i].re, PATTERNS[i].ja), en: zh.replace(PATTERNS[i].re, PATTERNS[i].en) };
    }
    return null;
  }

  function translateValue(node, attr) {
    var current = attr ? node.getAttribute(attr) : node.nodeValue;
    if (!current || !current.trim()) return;
    if (!originals.has(node)) originals.set(node, {});
    var store = originals.get(node);
    var storeKey = attr || 'text';
    // 原文快照：首次记录当前中文；之后始终用原文作为查字典的 key
    var original;
    if (storeKey in store) {
      original = store[storeKey];
    } else {
      original = current;
      store[storeKey] = original;
    }
    var trimmed = original.trim();
    if (/^[\d\s·:：/–—.\-+%]+$/.test(trimmed)) return; // 纯数字/符号跳过
    var entry = lookup(trimmed);
    if (!entry) return;
    // 保留首尾空白
    var prefix = original.match(/^\s*/)[0];
    var suffix = original.match(/\s*$/)[0];
    var replaced = lang === 'ja' ? entry.ja : lang === 'en' ? entry.en : trimmed;
    var value = prefix + replaced + suffix;
    if (attr) node.setAttribute(attr, value);
    else node.nodeValue = value;
  }

  function applyTo(root) {
    if (!root) return;
    var skip = '[data-i18n-skip]';
    // 文本节点
    var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, {
      acceptNode: function (node) {
        if (!node.nodeValue || !node.nodeValue.trim()) return NodeFilter.FILTER_REJECT;
        var p = node.parentElement;
        if (!p) return NodeFilter.FILTER_REJECT;
        if (p.closest(skip)) return NodeFilter.FILTER_REJECT;
        var tag = p.tagName.toLowerCase();
        if (tag === 'script' || tag === 'style' || tag === 'noscript') return NodeFilter.FILTER_REJECT;
        return NodeFilter.FILTER_ACCEPT;
      }
    });
    var nodes = [];
    while (walker.nextNode()) nodes.push(walker.currentNode);
    nodes.forEach(function (n) { translateValue(n, null); });
    // 属性
    var els = [];
    if (root.nodeType === 1) els.push(root);
    Array.prototype.push.apply(els, root.querySelectorAll ? root.querySelectorAll('*') : []);
    els.forEach(function (el) {
      if (el.closest && el.closest(skip)) return;
      ['placeholder', 'title', 'aria-label', 'alt'].forEach(function (a) {
        if (el.hasAttribute && el.hasAttribute(a)) translateValue(el, a);
      });
    });
  }

  function applyAll() {
    applyTo(document.body);
    // 标题与 html lang
    var titleMap = {
      zh: { site: '知间 · 内容发现', admin: '知间 · 内容管理后台' },
      ja: { site: '知間 · コンテンツ発見', admin: '知間 · コンテンツ管理' },
      en: { site: 'Zhijian · Discover', admin: 'Zhijian · CMS Dashboard' }
    };
    var t = titleMap[lang];
    document.title = document.body.classList.contains('admin-body') ? t.admin : t.site;
    document.documentElement.lang = lang === 'zh' ? 'zh-CN' : lang;
  }

  function setLang(next) {
    if (['zh', 'ja', 'en'].indexOf(next) < 0) return;
    lang = next;
    try { localStorage.setItem(LANG_KEY, next); } catch (e) { /* ignore */ }
    applyAll();
    updateSwitcher();
    try { document.dispatchEvent(new CustomEvent('i18n:change', { detail: { lang: next } })); } catch (e) { /* ignore */ }
  }

  var applying = false;
  function startObserver() {
    if (observer) return;
    observer = new MutationObserver(function (records) {
      if (applying || lang === 'zh') return; // 中文无需处理，且防止递归
      applying = true;
      try {
        records.forEach(function (r) {
          r.addedNodes.forEach(function (n) {
            if (n.nodeType === 1 || n.nodeType === 3) applyTo(n);
          });
        });
      } catch (e) { /* ignore */ }
      applying = false;
    });
    observer.observe(document.body, { childList: true, subtree: true });
  }

  function updateSwitcher() {
    if (!switcherEl) return;
    Array.prototype.forEach.call(switcherEl.querySelectorAll('[data-lang-option]'), function (b) {
      var active = b.getAttribute('data-lang-option') === lang;
      b.classList.toggle('is-active', active);
      b.setAttribute('aria-current', active ? 'true' : 'false');
    });
    var current = switcherEl.querySelector('.lang-current');
    if (current) {
      var found = LANGS.filter(function (l) { return l.id === lang; })[0];
      current.textContent = found ? found.short : '中';
    }
  }

  function buildSwitcher() {
    if (switcherEl) return;
    var isAdmin = document.body.classList.contains('admin-body');
    var host = isAdmin
      ? document.querySelector('.topbar-actions')
      : document.querySelector('.nav-actions');
    if (!host) return;
    var wrap = document.createElement('div');
    wrap.className = 'lang-switcher' + (isAdmin ? ' lang-switcher-admin' : '');
    wrap.setAttribute('data-i18n-skip', '');
    var btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'lang-toggle';
    btn.setAttribute('aria-label', 'Language / 语言');
    btn.setAttribute('aria-haspopup', 'true');
    btn.setAttribute('aria-expanded', 'false');
    btn.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c2.5 2.6 3.8 5.6 3.8 9S14.5 18.4 12 21c-2.5-2.6-3.8-5.6-3.8-9S9.5 5.6 12 3Z"/></svg><span class="lang-current">中</span>';
    var menu = document.createElement('div');
    menu.className = 'lang-menu';
    menu.setAttribute('role', 'menu');
    menu.setAttribute('aria-label', 'Language');
    menu.innerHTML = LANGS.map(function (l) {
      return '<button type="button" class="lang-option" role="menuitem" data-lang-option="' + l.id + '"><span class="lang-opt-short">' + l.short + '</span><span>' + l.label + '</span></button>';
    }).join('');
    wrap.appendChild(btn);
    wrap.appendChild(menu);
    // 插入到主题按钮之后、头像/登录之前（后台）或主题按钮之后（前台）
    var themeBtn = isAdmin ? document.getElementById('adminThemeToggle') : document.getElementById('themeToggle');
    if (themeBtn && themeBtn.nextSibling) host.insertBefore(wrap, themeBtn.nextSibling);
    else host.appendChild(wrap);
    switcherEl = wrap;

    btn.addEventListener('click', function (e) {
      e.stopPropagation();
      var open = wrap.classList.toggle('is-open');
      btn.setAttribute('aria-expanded', String(open));
    });
    menu.addEventListener('click', function (e) {
      var opt = e.target.closest('[data-lang-option]');
      if (!opt) return;
      e.stopPropagation();
      setLang(opt.getAttribute('data-lang-option'));
      wrap.classList.remove('is-open');
      btn.setAttribute('aria-expanded', 'false');
    });
    document.addEventListener('click', function (e) {
      if (!wrap.contains(e.target)) { wrap.classList.remove('is-open'); btn.setAttribute('aria-expanded', 'false'); }
    });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && wrap.classList.contains('is-open')) { wrap.classList.remove('is-open'); btn.setAttribute('aria-expanded', 'false'); }
    });
    updateSwitcher();
  }

  function init() {
    try {
      var saved = localStorage.getItem(LANG_KEY);
      if (['zh', 'ja', 'en'].indexOf(saved) >= 0) lang = saved;
    } catch (e) { /* ignore */ }
    if (lang !== 'zh') applyAll();
    buildSwitcher();
    startObserver();
  }

  window.I18n = {
    getLang: getLang,
    setLang: setLang,
    t: function (zh) { var e = lookup(zh); return e ? (lang === 'ja' ? e.ja : lang === 'en' ? e.en : zh) : zh; },
    apply: applyTo,
    langs: LANGS
  };

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})(window, document);
