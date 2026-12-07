import { Moderation } from '../../components/Moderation';
import '../../home.css';
export const metadata={title:'Kiểm duyệt | JobConnect',robots:{index:false,follow:false}};
export default async function Page({searchParams}){return <Moderation tab={(await searchParams).tab}/>;}
