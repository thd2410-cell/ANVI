type ImagePreviewModalProps = {
  imageUrl: string;
  alt: string;
  onClose: () => void;
};

export function ImagePreviewModal({ imageUrl, alt, onClose }: ImagePreviewModalProps) {
  return (
    <div
      className="fixed inset-0 z-[120] flex h-screen w-screen cursor-zoom-out items-center justify-center bg-black/95"
      role="button"
      tabIndex={0}
      aria-label="확대 이미지 닫기"
      onClick={onClose}
      onKeyDown={(event) => {
        if (event.key === 'Escape' || event.key === 'Enter' || event.key === ' ') {
          onClose();
        }
      }}
    >
      <div className="relative flex h-screen w-screen items-center justify-center p-4 sm:p-6">
        <p className="pointer-events-none absolute left-4 top-4 z-10 max-w-[calc(100%-2rem)] truncate rounded-full bg-black/70 px-4 py-2 text-sm font-bold text-white shadow-lg sm:left-6 sm:top-6 sm:max-w-[calc(100%-3rem)]">
          {alt}
        </p>
        <img src={imageUrl} alt={alt} className="h-full w-full object-contain" draggable={false} />
      </div>
    </div>
  );
}
