CADENCE — SINGLE-PAGE WEBSITE

The complete website is served from index.html. All internal navigation uses section anchors
(#home, #features, #tools, #screens, #download, #faq and #privacy), so navigation scrolls
within the same long page instead of opening separate HTML pages.

Contents:
- index.html: complete single-page site
- assets/style.css: responsive styling and motion
- assets/app.js: tool/screenshot filters, screenshot lightbox, scroll reveal, active-section
  navigation, and live download links sourced from the latest GitHub release
- assets/: app screenshots and icons
- manifest.webmanifest, robots.txt and sitemap.xml

To preview locally, open index.html in a browser or run a local static HTTP server in this folder.
The project is static HTML/CSS/JavaScript and can be deployed directly to GitHub Pages or any
ordinary static hosting service.

Download section:
- Reads https://api.github.com/repos/sinlavi/cadence/releases/latest at page load.
- Lists the APK assets and their matching .sha256 files from the newest published release.
- Shows GitHub-provided SHA-256 digests when available and links to that release's source archives.
- Falls back to the GitHub latest-release page if the API cannot be reached. No app version is
  hard-coded into the website.
