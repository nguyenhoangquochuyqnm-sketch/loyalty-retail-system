import './copy-button.scss';

import React, { useEffect, useId, useState } from 'react';

import { faCheck, faCopy } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

export interface CopyButtonProps {
  targetId?: string;
  text?: string;
  label?: string;
  ariaLabel?: string;
  className?: string;
}

const buttonTimers = new WeakMap<HTMLButtonElement, number>();
let lastCopyAnnouncement = '';
let listenersRegistered = false;

const legacyCopy = (text: string): boolean => {
  const field = Object.assign(document.createElement('textarea'), { value: text });
  field.setAttribute('readonly', '');
  field.style.cssText = 'position:fixed;inset-block-start:0;opacity:0';
  document.body.append(field);
  field.select();
  try {
    return document.execCommand('copy');
  } catch {
    return false;
  } finally {
    field.remove();
  }
};

const showCopyFeedback = (button: HTMLButtonElement, ok: boolean) => {
  const tip = button.nextElementSibling as HTMLElement | null;
  const previousTimer = buttonTimers.get(button);
  if (previousTimer !== undefined) {
    window.clearTimeout(previousTimer);
  }
  button.removeAttribute('data-copied');
  button.removeAttribute('data-failed');

  let message = ok ? 'Copied' : 'Copy failed';
  if (message === lastCopyAnnouncement) {
    message += '\u00A0';
  }
  lastCopyAnnouncement = message;

  if (tip) {
    tip.textContent = '';
  }
  void button.offsetWidth;
  button.setAttribute(ok ? 'data-copied' : 'data-failed', '');
  requestAnimationFrame(() => {
    if (tip) {
      tip.textContent = message;
    }
  });

  const timer = window.setTimeout(() => {
    button.removeAttribute('data-copied');
    button.removeAttribute('data-failed');
    if (tip) {
      tip.textContent = '';
    }
  }, 2000);
  buttonTimers.set(button, timer);
};

const readTargetText = (target: Element): string => {
  if (target instanceof HTMLInputElement || target instanceof HTMLTextAreaElement) {
    return target.value.trim();
  }
  if (target instanceof HTMLElement) {
    return (target.innerText || target.textContent || '').trim();
  }
  return (target.textContent || '').trim();
};

const performCopyFromTarget = async (button: HTMLButtonElement, target: Element | null) => {
  if (!target) {
    return;
  }
  const value = readTargetText(target);
  if (!value) {
    return;
  }
  try {
    if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
      await navigator.clipboard.writeText(value);
    } else if (!legacyCopy(value)) {
      throw new Error('Copy failed');
    }
    showCopyFeedback(button, true);
  } catch {
    if (legacyCopy(value)) {
      showCopyFeedback(button, true);
    } else {
      showCopyFeedback(button, false);
    }
  }
};

const ensureGlobalCopyListeners = () => {
  if (listenersRegistered || typeof document === 'undefined') {
    return;
  }
  listenersRegistered = true;

  if ('CommandEvent' in globalThis) {
    document.addEventListener(
      'command',
      (event: Event) => {
        const cmdEvent = event as Event & { command?: string; source?: Element | null; target?: EventTarget | null };
        if (cmdEvent.command === '--copy' && cmdEvent.source instanceof HTMLButtonElement) {
          const target = cmdEvent.target instanceof Element ? cmdEvent.target : null;
          void performCopyFromTarget(cmdEvent.source, target);
        }
      },
      true,
    );
  } else {
    document.addEventListener('click', event => {
      const targetEl = event.target instanceof Element ? event.target : null;
      const button = targetEl?.closest('button[command="--copy"]');
      if (!(button instanceof HTMLButtonElement)) {
        return;
      }
      const targetId = button.getAttribute('commandfor');
      const target = targetId ? document.getElementById(targetId) : null;
      void performCopyFromTarget(button, target);
    });
  }
};

export const CopyButton = ({ targetId, text, label = 'Copy', ariaLabel, className = '' }: CopyButtonProps) => {
  const generatedId = useId();
  const resolvedTargetId = targetId ?? `copy-src-${generatedId}`;
  const [copiedVisual, setCopiedVisual] = useState(false);

  useEffect(() => {
    ensureGlobalCopyListeners();
  }, []);

  const handleVisualSync = (event: React.MouseEvent<HTMLButtonElement>) => {
    const button = event.currentTarget;
    window.setTimeout(() => {
      if (button.hasAttribute('data-copied')) {
        setCopiedVisual(true);
        window.setTimeout(() => setCopiedVisual(false), 2000);
      }
    }, 50);
  };

  return (
    <span className={`copy-control ${className}`.trim()}>
      {!targetId && text !== undefined && (
        <span id={resolvedTargetId} className="visually-hidden">
          {text}
        </span>
      )}
      <button
        type="button"
        className="copy-button"
        onClick={handleVisualSync}
        aria-label={!label ? (ariaLabel ?? 'Copy value') : undefined}
        {...({ command: '--copy', commandfor: resolvedTargetId } as Record<string, string>)}
      >
        <FontAwesomeIcon icon={copiedVisual ? faCheck : faCopy} aria-hidden="true" />
        {label && <span>{label}</span>}
      </button>
      <span className="copy-tip" role="status" />
    </span>
  );
};

export default CopyButton;
