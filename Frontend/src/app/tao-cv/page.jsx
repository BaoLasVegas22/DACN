import { CvEditor } from '../../components/CvEditor';
import '../../home.css';
import '../../cv-builder.css';
export const metadata={title:'Tạo CV từ mẫu có sẵn | JobConnect',description:'Tạo CV, lưu nhiều hồ sơ và xuất PDF để ứng tuyển.'};
export default async function Page({searchParams}) {const params=await searchParams;const id=Number(params.id);return <CvEditor resumeId={Number.isSafeInteger(id)&&id>0?id:undefined}/>;}
