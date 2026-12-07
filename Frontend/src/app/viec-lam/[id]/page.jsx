import {notFound} from 'next/navigation';
import {serverJob,jobStructuredData,siteUrl} from '../../../server-catalog';
import {JobPage} from '../../../components/JobPage';
import '../../../home.css';
export async function generateMetadata({params}){const {id}=await params;const detail=await serverJob(id);if(!detail)return {title:'Không tìm thấy việc làm'};return {title:`${detail.job.title} – ${detail.job.company.name} | JobConnect`,description:detail.description.slice(0,160),alternates:{canonical:`${siteUrl}/viec-lam/${id}`}};}
export default async function Page({params}){const {id}=await params;const detail=await serverJob(id);if(!detail)notFound();return <><script type="application/ld+json" dangerouslySetInnerHTML={{__html:JSON.stringify(jobStructuredData(detail)).replace(/</g,'\\u003c')}}/><JobPage detail={detail}/></>;}
