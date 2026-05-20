import { AnimatePresence, motion, useReducedMotion } from 'framer-motion';
import type { CSSProperties } from 'react';

type AnimatedNumberTextProps = {
  value: number | string;
  className?: string;
  digitClassName?: string;
  style?: CSSProperties;
};

const digitTransition = {
  type: 'spring' as const,
  stiffness: 420,
  damping: 34,
  mass: 0.7
};

export function AnimatedNumberText({ value, className = '', digitClassName = '', style }: AnimatedNumberTextProps) {
  const prefersReducedMotion = useReducedMotion();
  const text = String(value);

  return (
    <span className={`inline-flex items-center whitespace-pre align-middle leading-none tabular-nums ${className}`} style={style}>
      {Array.from(text).map((char, index) => {
        if (!/\d/.test(char)) {
          return (
            <span key={`text-${index}-${char}`} className="inline-flex h-[1em] items-center leading-none">
              {char}
            </span>
          );
        }

        if (prefersReducedMotion) {
          return (
            <span key={`digit-${index}`} className={`inline-flex h-[1em] min-w-[0.62em] items-center justify-center leading-none ${digitClassName}`}>
              {char}
            </span>
          );
        }

        return (
          <span key={`slot-${index}`} className={`relative inline-flex h-[1em] min-w-[0.62em] overflow-hidden align-middle leading-none ${digitClassName}`}>
            <AnimatePresence initial={false}>
              <motion.span
                key={`digit-${index}-${char}`}
                initial={{ y: '100%', opacity: 0 }}
                animate={{ y: '0%', opacity: 1 }}
                exit={{ y: '-100%', opacity: 0 }}
                transition={digitTransition}
                className="absolute inset-0 flex items-center justify-center leading-none"
              >
                {char}
              </motion.span>
            </AnimatePresence>
          </span>
        );
      })}
    </span>
  );
}
