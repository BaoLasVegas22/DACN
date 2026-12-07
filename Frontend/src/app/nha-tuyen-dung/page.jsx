import { EmployerWorkspace } from '../../components/EmployerWorkspace';
import '../../home.css';
import '../../cv-builder.css';
export const metadata={title:'Quản lý tuyển dụng | JobConnect',robots:{index:false,follow:false}};
export default async function Page({searchParams}){const params=await searchParams;const id=Number(params.job);return <EmployerWorkspace tab={params.tab} jobId={Number.isSafeInteger(id)&&id>0?id:0}/>;}
