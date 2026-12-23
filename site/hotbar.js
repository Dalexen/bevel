// Glides the hotbar selector to the section that is on screen, like picking a slot in the game.
const bar = document.querySelector('.hotbar');
const links = [...bar.querySelectorAll('a')];
const sections = links.map(link => document.querySelector(link.hash));

function update() {
  const line = innerHeight * 0.4;
  let current = sections.findLastIndex(section => section.getBoundingClientRect().top <= line);
  // The last section can be too short to ever reach the line.
  if (innerHeight + scrollY >= document.documentElement.scrollHeight - 4) current = sections.length - 1;
  current = Math.max(current, 0);
  bar.style.setProperty('--slot', current);
  links.forEach((link, i) => i === current ? link.setAttribute('aria-current', 'true') : link.removeAttribute('aria-current'));
}

addEventListener('scroll', update, { passive: true });
addEventListener('resize', update);
update();
