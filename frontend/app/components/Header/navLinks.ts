export type NavLink = { href: string; label: string };

const navLinks: NavLink[] = [
  { href: '/', label: 'Homepage' },
  { href: '/shop', label: 'All' },
  { href: '/shop/tents-shelters', label: 'Tents & Shelters' },
  { href: '/shop/sleeping-gear', label: 'Sleeping Gear' },
  { href: '/shop/backpacks-bags', label: 'Backpacks' },
  { href: '/shop/outdoor-clothing', label: 'Clothing' },
  { href: '/shop/footwear', label: 'Footwear' },
  { href: '/shop/camp-kitchen', label: 'Camp Kitchen' },
  { href: '/shop/gear-accessories', label: 'Gear & Accessories' },
];

export default navLinks;
