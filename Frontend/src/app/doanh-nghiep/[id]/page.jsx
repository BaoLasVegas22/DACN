import {notFound} from 'next/navigation';
import {serverCompany,siteUrl} from '../../../server-catalog';
import {CompanyPage} from '../../../components/CompanyPage';
import '../../../home.css';
export async function generateMetadata({params}){const {id}=await params;const data=await serverCompany(id);return data?{title:`${data.company.name} tuyển dụng | JobConnect`,description:data.company.introduction.slice(0,160),alternates:{canonical:`${siteUrl}/doanh-nghiep/${id}`}}:{title:'Không tìm thấy doanh nghiệp'};}
export default async function Page({params}){const data=await serverCompany((await params).id);if(!data)notFound();return <CompanyPage data={data}/>;}
