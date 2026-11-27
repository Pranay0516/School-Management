const menuToggle = document.querySelector('.menu-toggle');
const navigationLinks = document.querySelector('.navigation-links');

menuToggle?.addEventListener('click', () => {
  const isExpanded = menuToggle.getAttribute('aria-expanded') === 'true';
  menuToggle.setAttribute('aria-expanded', String(!isExpanded));
  menuToggle.setAttribute('aria-label', isExpanded ? 'Open navigation menu' : 'Close navigation menu');
  navigationLinks?.classList.toggle('is-open', !isExpanded);
});

navigationLinks?.querySelectorAll('a').forEach((link) => {
  link.addEventListener('click', () => {
    menuToggle?.setAttribute('aria-expanded', 'false');
    menuToggle?.setAttribute('aria-label', 'Open navigation menu');
    navigationLinks.classList.remove('is-open');
  });
});

const productScreenshot = document.querySelector('#product-screenshot');
const productTitle = document.querySelector('[data-product-title]');
const productCaption = document.querySelector('[data-product-caption]');
const productViews = {
  dashboard: {
    src: './assets/app-dashboard.png',
    alt: 'Skoolversa platform overview showing school records, subdomains, status, and management controls, with sample data.',
    title: 'Skoolversa · Platform overview',
    caption: 'Real Skoolversa platform screen · sample school data',
    width: '1620',
    height: '1562',
  },
  login: {
    src: './assets/app-login.png',
    alt: 'Skoolversa sign-in page branded for Riverdale Academy, with email or school ID and password fields.',
    title: 'Riverdale Academy · School sign-in',
    caption: 'Real Skoolversa school sign-in · sample school branding',
    width: '1600',
    height: '2000',
  },
};

document.querySelectorAll('[data-product-view]').forEach((button) => {
  button.addEventListener('click', () => {
    const view = productViews[button.dataset.productView];
    if (!view || !productScreenshot || !productTitle || !productCaption) return;

    if (!productScreenshot.src.endsWith(view.src)) {
      productScreenshot.classList.add('is-changing');
      productScreenshot.addEventListener('load', () => {
        productScreenshot.classList.remove('is-changing');
      }, { once: true });
      productScreenshot.addEventListener('error', () => {
        productScreenshot.classList.remove('is-changing');
      }, { once: true });
      productScreenshot.src = view.src;
    }
    productScreenshot.alt = view.alt;
    productScreenshot.width = Number(view.width);
    productScreenshot.height = Number(view.height);
    productTitle.textContent = view.title;
    productCaption.textContent = view.caption;
    document.querySelectorAll('[data-product-view]').forEach((option) => {
      option.setAttribute('aria-pressed', String(option === button));
    });
  });
});

const revealElements = document.querySelectorAll('.reveal');
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

if ('IntersectionObserver' in window && !reducedMotion) {
  const revealObserver = new IntersectionObserver((entries, observer) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        entry.target.classList.add('is-visible');
        observer.unobserve(entry.target);
      }
    });
  }, { threshold: 0.12 });

  revealElements.forEach((element) => revealObserver.observe(element));
} else {
  revealElements.forEach((element) => element.classList.add('is-visible'));
}

document.querySelector('#current-year').textContent = String(new Date().getFullYear());
