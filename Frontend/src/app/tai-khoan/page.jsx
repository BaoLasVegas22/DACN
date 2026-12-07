import { AccountDashboard } from '../../components/AccountDashboard';
import '../../home.css';
import '../../cv-builder.css';
export const metadata={title:'Tài khoản của tôi | JobConnect',robots:{index:false,follow:false}};
export default async function Page({searchParams}) {return <AccountDashboard tab={(await searchParams).tab}/>;}
