I want to build a web site config system, which has two parts, one for all user to visit, I call it site front; and the other is for site admin which only site manager can vist with username and password.
- site manager can publish articles through the admin UI, and article support free to access or need subscribe to visit, when no subscribed, only parts of the article can be visit by users
- site admin can create users with different roles(such as editor, admin, auditor), different roles user can login to the admin UI to create or audit articles, only approved articles can be publish access.
- articles can be marked with different tags(5-10 maxmium, can be config by the admin system)
- each article has summary and main content, the content can include image/video/audio
- there's media management module for this website(user can upload files through this module, and files can be stored into a abstract layer, the implement layer could be file/object storage etc.)