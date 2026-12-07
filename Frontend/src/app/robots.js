import {siteUrl} from '../server-catalog';

export default function robots(){
 return {rules:{userAgent:'*',allow:'/',disallow:['/api/','/tai-khoan','/nha-tuyen-dung','/quan-tri','/dang-nhap','/dang-ky','/quen-mat-khau','/dat-lai-mat-khau','/xac-thuc-email']},sitemap:`${siteUrl}/sitemap.xml`};
}
