type ImagePreviewModalProps = {
  imageUrl: string;
  alt: string;
  onClose: () => void;
};

export function ImagePreviewModal({ imageUrl, alt, onClose }: ImagePreviewModalProps) {
  return (
    <div className="fixed inset-0 z-[120] flex items-center justify-center bg-slate-950/75 px-6 py-8" onClick={onClose}>
      <div className="flex max-h-full w-full max-w-6xl flex-col overflow-hidden rounded-[1.5rem] bg-white shadow-[0_30px_90px_rgba(15,23,42,0.32)]" onClick={(event) => event.stopPropagation()}>
        <div className="flex shrink-0 items-center justify-between border-b border-slate-200 px-5 py-4">
          <p className="truncate text-sm font-bold text-slate-600">{alt}</p>
          <button type="button" onClick={onClose} className="rounded-lg border border-slate-200 px-3 py-2 text-sm font-bold text-slate-600 transition hover:bg-slate-50">
            닫기
          </button>
        </div>
        <div className="flex min-h-0 flex-1 items-center justify-center bg-slate-50 p-4">
          <img src={imageUrl} alt={alt} className="max-h-[78vh] max-w-full object-contain" />
        </div>
      </div>
    </div>
  );
}
