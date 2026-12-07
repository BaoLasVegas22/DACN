import {siteUrl} from '../server-catalog';

export default function sitemap(){
 return ['','/tim-viec-lam','/tao-cv','/huong-dan'].map(path=>({url:`${siteUrl}${path}`}));
}
