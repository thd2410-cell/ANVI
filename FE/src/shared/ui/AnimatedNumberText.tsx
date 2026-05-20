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
    <span className={`inline-flex items-baseline whitespace-pre tabular-nums ${className}`} style={style}>
      {Array.from(text).map((char, index) => {
        if (!/\d/.test(char)) {
          return (
            <span key={`text-${index}-${char}`} className="inline-block">
              {char}
            </span>
          );
        }

        if (prefersReducedMotion) {
          return (
            <span key={`digit-${index}`} className={`inline-block min-w-[0.62em] text-center ${digitClassName}`}>
              {char}
            </span>
          );
        }

        return (
          <span key={`slot-${index}`} className={`relative inline-block h-[1em] min-w-[0.62em] overflow-hidden text-center align-[-0.08em] leading-none ${digitClassName}`}>
            <AnimatePresence initial={false} mode="popLayout">
              <motion.span
                key={`digit-${index}-${char}`}
                initial={{ y: '100%', opacity: 0 }}
                animate={{ y: '0%', opacity: 1 }}
                exit={{ y: '-100%', opacity: 0 }}
                transition={digitTransition}
                className="block h-[1em] leading-none"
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
