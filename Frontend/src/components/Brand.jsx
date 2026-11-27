import Link from 'next/link';
import { Icon } from './Icon';

export function Brand() {
  return <Link className="brand" href="/" aria-label="JobConnect — Trang chủ">
    <span className="brand-symbol"><Icon name="briefcase" size={23} /></span>
    <span>Job<span className="brand-accent">Connect</span></span>
  </Link>;
}
