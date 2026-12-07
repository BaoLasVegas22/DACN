import {Recovery} from '../../components/Recovery';
import '../../home.css';
export const metadata={title:'Khôi phục tài khoản | JobConnect',robots:{index:false,follow:false}};
export default async function Page({searchParams}){return <Recovery mode={(await searchParams).mode==='resend'?'resend':'forgot'}/>;}
