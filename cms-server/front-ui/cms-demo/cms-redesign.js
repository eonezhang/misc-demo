/* Keeps the redesign navigable without changing the original demo routes. */
(function () {
  const D = window.CMS_DEMO;
  if (!D) return;

  const routePattern = /cms-(home|articles|article|explore|tags|login)\.html/g;
  function redesignHref(href) {
    return href.replace(routePattern, "cms-$1-redesign.html");
  }

  D.articlePath = function (slug) {
    return "cms-article-redesign.html?slug=" + encodeURIComponent(slug);
  };

  const originalTopbar = D.topbar;
  D.topbar = function (active) {
    return redesignHref(originalTopbar(active));
  };

  const originalFooter = D.footer;
  D.footer = function () {
    return redesignHref(originalFooter());
  };

  const originalMount = D.mount;
  D.mount = function () {
    originalMount();
    document.querySelectorAll('a[href^="cms-"]').forEach(function (anchor) {
      anchor.setAttribute("href", redesignHref(anchor.getAttribute("href")));
    });

    const revealTargets = document.querySelectorAll(
      ".module, .text-card, .card, .explore-module, #article-root > article"
    );
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches || !("IntersectionObserver" in window)) {
      return;
    }

    const observer = new IntersectionObserver(
      function (entries, currentObserver) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            currentObserver.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.12, rootMargin: "0px 0px -32px 0px" }
    );
    revealTargets.forEach(function (element, index) {
      element.style.setProperty("--reveal-index", String(index % 6));
      element.classList.add("reveal");
      observer.observe(element);
    });
  };
})();
