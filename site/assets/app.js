(function () {
  'use strict';

  var $ = function (selector, root) {
    return (root || document).querySelector(selector);
  };
  var $$ = function (selector, root) {
    return Array.prototype.slice.call((root || document).querySelectorAll(selector));
  };

  /* Independent filters: tools search never affects the screenshot gallery. */
  function setupFilters(rootSelector, itemSelector, querySelector, emptySelector) {
    var root = $(rootSelector);
    if (!root) return;

    var items = $$(itemSelector, root);
    var filters = $('.filters', root);
    var query = querySelector ? $(querySelector, root) : null;
    var empty = emptySelector ? $(emptySelector, root) : null;
    var category = 'all';

    var apply = function () {
      var term = query ? query.value.trim().toLowerCase() : '';
      var visible = 0;
      items.forEach(function (item) {
        var cats = (item.dataset.cat || '').split(/\s+/);
        var categoryMatches = category === 'all' || cats.indexOf(category) !== -1;
        var textMatches = !term || item.textContent.toLowerCase().indexOf(term) !== -1;
        var show = categoryMatches && textMatches;
        item.hidden = !show;
        if (show) visible += 1;
      });
      if (empty) empty.hidden = visible > 0;
    };

    if (filters) {
      $$('.chip[data-f]', filters).forEach(function (chip) {
        chip.addEventListener('click', function () {
          $$('.chip[data-f]', filters).forEach(function (item) {
            item.setAttribute('aria-pressed', String(item === chip));
          });
          category = chip.dataset.f || 'all';
          apply();
        });
      });
    }
    if (query) query.addEventListener('input', apply);
    apply();
  }

  setupFilters('#tools', '.card', '#tool-query', '#tool-empty');
  setupFilters('#screens', '.gal button', null, '#screen-empty');

  /* Screenshot lightbox with keyboard and touch navigation. */
  var lightbox = $('dialog.lb');
  if (lightbox && typeof lightbox.showModal === 'function') {
    var shots = $$('.gal button', $('#screens'));
    var current = 0;
    var lightboxImage = $('img', lightbox);
    var lightboxTitle = $('.t', lightbox);

    var visibleShots = function () { return shots.filter(function (shot) { return !shot.hidden; }); };
    var showShot = function (index) {
      var visible = visibleShots();
      if (!visible.length) return;
      current = (index + visible.length) % visible.length;
      var shot = visible[current];
      lightboxImage.src = shot.dataset.src;
      lightboxImage.alt = shot.dataset.t || 'Cadence screenshot';
      lightboxTitle.textContent = (shot.dataset.t || 'Screenshot') + '  (' + (current + 1) + '/' + visible.length + ')';
    };

    shots.forEach(function (shot) {
      shot.addEventListener('click', function () {
        var visible = visibleShots();
        var index = visible.indexOf(shot);
        if (index < 0) return;
        lightbox.showModal();
        showShot(index);
      });
    });

    var closeButton = $('.x', lightbox);
    var previousButton = $('.pv', lightbox);
    var nextButton = $('.nx', lightbox);
    if (closeButton) closeButton.addEventListener('click', function () { lightbox.close(); });
    if (previousButton) previousButton.addEventListener('click', function () { showShot(current - 1); });
    if (nextButton) nextButton.addEventListener('click', function () { showShot(current + 1); });

    lightbox.addEventListener('click', function (event) {
      if (event.target === lightbox || event.target.className === 'in') lightbox.close();
    });
    document.addEventListener('keydown', function (event) {
      if (!lightbox.open) return;
      if (event.key === 'ArrowLeft') showShot(current - 1);
      if (event.key === 'ArrowRight') showShot(current + 1);
      if (event.key === 'Escape') lightbox.close();
    });
    var touchStartX = 0;
    lightbox.addEventListener('touchstart', function (event) {
      if (event.touches.length) touchStartX = event.touches[0].clientX;
    }, { passive: true });
    lightbox.addEventListener('touchend', function (event) {
      if (!event.changedTouches.length) return;
      var difference = event.changedTouches[0].clientX - touchStartX;
      if (Math.abs(difference) > 48) showShot(current + (difference < 0 ? 1 : -1));
    }, { passive: true });
  }

  /* Reveal content as it enters the viewport, respecting reduced-motion preferences. */
  var reduceMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var revealTargets = $$('#overview, .page-head, section.s, .feature, .tile, .stat, .card, .gal button, .get, .steps li, details');
  if ('IntersectionObserver' in window && !reduceMotion) {
    var revealObserver = new IntersectionObserver(function (entries, observer) {
      entries.forEach(function (entry) {
        if (!entry.isIntersecting) return;
        entry.target.classList.add('is-visible');
        observer.unobserve(entry.target);
      });
    }, { threshold: 0.08, rootMargin: '0px 0px -28px 0px' });

    revealTargets.forEach(function (element, index) {
      element.classList.add('reveal');
      element.style.setProperty('--reveal-delay', ((index % 4) * 55) + 'ms');
      revealObserver.observe(element);
    });
  }


  /* Load APKs and source archives from the current GitHub latest release. */
  (function setupLatestRelease() {
    var releaseApi = 'https://api.github.com/repos/sinlavi/cadence/releases/latest';
    var releasePage = 'https://github.com/sinlavi/cadence/releases/latest';
    var info = $('#release-info');
    var title = $('#release-panel-title');
    var assetsRoot = $('#release-assets');
    var notes = $('#release-notes');
    var sourceZip = $('#release-source-zip');
    var sourceTar = $('#release-source-tar');
    if (!info || !title || !assetsRoot) return;

    var architecture = function (name) {
      var lower = name.toLowerCase();
      if (lower.indexOf('universal') !== -1) return { title: 'Universal', detail: 'One package for most Android devices', short: 'Broad compatibility' };
      if (lower.indexOf('arm64-v8a') !== -1) return { title: 'ARM 64-bit', detail: 'For most modern Android phones and tablets', short: 'Modern ARM devices' };
      if (lower.indexOf('armeabi-v7a') !== -1) return { title: 'ARM 32-bit', detail: 'For older 32-bit ARM devices', short: 'Older ARM devices' };
      if (lower.indexOf('x86_64') !== -1) return { title: 'x86 64-bit', detail: 'For 64-bit Intel or AMD Android devices', short: '64-bit x86 devices' };
      if (/(^|[-_])x86([-.]|$)/.test(lower)) return { title: 'x86 32-bit', detail: 'For 32-bit Intel or AMD Android devices', short: '32-bit x86 devices' };
      return { title: name.replace(/\.apk$/i, ''), detail: 'Android installation package', short: 'Android APK' };
    };
    var formatSize = function (bytes) {
      var value = Number(bytes) || 0;
      if (value >= 1048576) return (value / 1048576).toFixed(1) + ' MB';
      if (value >= 1024) return Math.round(value / 1024) + ' KB';
      return value + ' B';
    };
    var makeLink = function (href, label, className) {
      var link = document.createElement('a');
      link.href = href;
      link.textContent = label;
      if (className) link.className = className;
      link.target = '_blank';
      link.rel = 'noopener noreferrer';
      return link;
    };
    var makeApkCard = function (asset, checksum) {
      var arch = architecture(asset.name);
      var card = document.createElement('article');
      card.className = 'release-card-wrap';
      if (asset.name.toLowerCase().indexOf('universal') !== -1) card.classList.add('is-universal');

      var main = document.createElement('div');
      main.className = 'release-card-main';
      var kind = document.createElement('span');
      kind.className = 'release-kind';
      kind.textContent = 'APK';
      var copy = document.createElement('span');
      copy.className = 'release-card-copy';
      var name = document.createElement('strong');
      name.textContent = arch.title;
      var detail = document.createElement('small');
      detail.textContent = arch.detail;
      copy.appendChild(name);
      copy.appendChild(detail);
      main.appendChild(kind);
      main.appendChild(copy);
      if (card.classList.contains('is-universal')) {
        var note = document.createElement('span');
        note.className = 'release-fit';
        note.textContent = 'Universal';
        main.appendChild(note);
      }
      card.appendChild(main);

      var file = document.createElement('p');
      file.className = 'release-file';
      file.textContent = asset.name + ' · ' + formatSize(asset.size);
      card.appendChild(file);

      var actions = document.createElement('div');
      actions.className = 'release-actions';
      var download = makeLink(asset.browser_download_url, 'Download APK', 'btn fill');
      download.setAttribute('aria-label', 'Download ' + asset.name);
      actions.appendChild(download);
      if (checksum) actions.appendChild(makeLink(checksum.browser_download_url, 'SHA-256 file', 'release-checksum-link'));
      card.appendChild(actions);

      return card;
    };
    fetch(releaseApi, { headers: { Accept: 'application/vnd.github+json' } })
      .then(function (response) {
        if (!response.ok) throw new Error('GitHub returned ' + response.status);
        return response.json();
      })
      .then(function (release) {
        var allAssets = Array.isArray(release.assets) ? release.assets : [];
        var apks = allAssets.filter(function (asset) { return /\.apk$/i.test(asset.name); });
        var checksumByName = {};
        allAssets.forEach(function (asset) { checksumByName[asset.name.toLowerCase()] = asset; });
        var order = ['universal', 'arm64-v8a', 'armeabi-v7a', 'x86_64', 'x86'];
        apks.sort(function (a, b) {
          var rank = function (name) {
            var lower = name.toLowerCase();
            for (var i = 0; i < order.length; i += 1) if (lower.indexOf(order[i]) !== -1) return i;
            return order.length;
          };
          return rank(a.name) - rank(b.name);
        });

        title.textContent = release.name || release.tag_name || 'Latest Android release';
        var published = release.published_at ? new Date(release.published_at) : null;
        var dateText = published && !isNaN(published.getTime())
          ? 'Published ' + published.toLocaleDateString(undefined, { year: 'numeric', month: 'long', day: 'numeric' })
          : 'Latest published GitHub release';
        info.textContent = dateText;
        var count = $('#release-count');
        if (count) count.textContent = apks.length ? apks.length + ' device builds' : 'No APK builds attached';
        if (notes) notes.href = release.html_url || releasePage;
        var cta = $('#latest-release-cta');
        if (cta) cta.href = release.html_url || releasePage;
        if (sourceZip && release.zipball_url) sourceZip.href = release.zipball_url;
        if (sourceTar && release.tarball_url) sourceTar.href = release.tarball_url;
        if (sourceZip) sourceZip.setAttribute('download', '');
        if (sourceTar) sourceTar.setAttribute('download', '');

        assetsRoot.replaceChildren();
        if (!apks.length) {
          var none = document.createElement('p');
          none.className = 'release-error';
          none.textContent = 'No APK files were attached to this release. Open the release page to view its assets.';
          assetsRoot.appendChild(none);
          assetsRoot.appendChild(makeLink(release.html_url || releasePage, 'Open latest release', 'btn line'));
          return;
        }
        apks.forEach(function (asset) {
          var checksum = checksumByName[(asset.name + '.sha256').toLowerCase()];
          assetsRoot.appendChild(makeApkCard(asset, checksum));
        });
      })
      .catch(function () {
        info.textContent = 'Live release details could not be loaded.';
        var count = $('#release-count');
        if (count) count.textContent = 'Open GitHub for current builds';
        var fallback = document.createElement('a');
        fallback.className = 'release-error';
        fallback.href = releasePage;
        fallback.target = '_blank';
        fallback.rel = 'noopener noreferrer';
        fallback.textContent = 'Open the latest GitHub release';
        assetsRoot.replaceChildren(fallback);
        if (notes) notes.href = releasePage;
      });
  })();

  /* Keep the active in-page navigation item in sync with the current section. */
  var navSections = ['home', 'features', 'tools', 'screens', 'download', 'faq', 'privacy'];
  if ('IntersectionObserver' in window) {
    var sectionObserver = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (!entry.isIntersecting) return;
        var id = entry.target.id;
        $$('header nav a[href^="#"], .tabs a[href^="#"]').forEach(function (link) {
          if (navSections.indexOf(id) !== -1 && link.getAttribute('href') === '#' + id) {
            link.setAttribute('aria-current', 'location');
          } else {
            link.removeAttribute('aria-current');
          }
        });
      });
    }, { rootMargin: '-28% 0px -62% 0px', threshold: 0 });
    navSections.forEach(function (id) {
      var section = document.getElementById(id);
      if (section) sectionObserver.observe(section);
    });
  }
})();
