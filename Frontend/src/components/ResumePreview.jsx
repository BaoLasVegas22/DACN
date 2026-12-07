import { CV_FIELDS } from '../recruitment-api';
export function ResumePreview({cv,example=false}){
 const section=name=>{const label=CV_FIELDS.find(field=>field[0]===name)[1];if(!example&&!cv[name]?.trim())return null;return <section className={`cv-section cv-${name}`} key={name}><h3>{label}</h3><p className={!cv[name]?'cv-example':undefined}>{cv[name]||`Nhập ${label.toLowerCase()} của bạn.`}</p></section>;};
 return <article className={`cv-sheet ${cv.template||'modern'}`} aria-label="Nội dung CV"><header className="cv-sheet-header"><h2>{cv.name||'HỌ VÀ TÊN CỦA BẠN'}</h2><p>{cv.title||'Vị trí muốn ứng tuyển'}</p></header><div className="cv-contact">{['email','phone','location'].map(name=>cv[name]&&<span key={name}>{cv[name]}</span>)}</div>{['summary','experience','education','skills'].map(section)}</article>;
}
