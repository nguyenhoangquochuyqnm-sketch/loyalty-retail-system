import React, { useState } from 'react';
import { Button, Form, InputGroup } from 'react-bootstrap';
import { type FieldError, type FieldValues, type RegisterOptions, type UseFormRegister } from 'react-hook-form';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import { faCircleExclamation, faEye, faEyeSlash } from '@fortawesome/free-solid-svg-icons';

interface IAuthFieldErrorProps {
  id: string;
  message?: string;
}

export const AuthFieldError = ({ id, message }: IAuthFieldErrorProps) => {
  if (!message) {
    return null;
  }

  return (
    <div id={id} className="loyalty-auth-error">
      <FontAwesomeIcon icon={faCircleExclamation} aria-hidden="true" />
      <span>
        <span className="visually-hidden">Error: </span>
        {message}
      </span>
    </div>
  );
};

interface IBaseAuthFieldProps {
  id: string;
  name: string;
  label: React.ReactNode;
  placeholder?: string;
  hint?: React.ReactNode;
  autoComplete?: string;
  enterKeyHint?: 'enter' | 'done' | 'go' | 'next' | 'previous' | 'search' | 'send';
  autoFocus?: boolean;
  required?: boolean;
  dataCy?: string;
  register: UseFormRegister<FieldValues>;
  rules?: RegisterOptions<FieldValues, string>;
  error?: FieldError;
  isTouched?: boolean;
}

interface IAuthTextFieldProps extends IBaseAuthFieldProps {
  type?: string;
  inputMode?: React.HTMLAttributes<HTMLInputElement>['inputMode'];
  spellCheck?: boolean;
  maxLength?: number;
  pattern?: string;
  inputClassName?: string;
}

const buildDescribedBy = (hintId: string | undefined, errorId: string, hasError: boolean): string | undefined => {
  const ids = [hintId, hasError ? errorId : undefined].filter((value): value is string => Boolean(value));
  return ids.length > 0 ? ids.join(' ') : undefined;
};

export const AuthTextField = ({
  id,
  name,
  label,
  type = 'text',
  placeholder,
  hint,
  autoComplete,
  enterKeyHint,
  inputMode,
  spellCheck,
  maxLength,
  pattern,
  autoFocus,
  required,
  dataCy,
  inputClassName,
  register,
  rules,
  error,
  isTouched,
}: IAuthTextFieldProps) => {
  const hintId = hint ? `${id}-hint` : undefined;
  const errorId = `${id}-error`;
  const hasError = Boolean(error?.message);

  return (
    <Form.Group className="loyalty-auth-field">
      <Form.Label id={`${id}-label`} htmlFor={id} className="loyalty-auth-label">
        {label}
      </Form.Label>
      {hint ? (
        <div id={hintId} className="loyalty-auth-hint">
          {hint}
        </div>
      ) : null}
      <Form.Control
        id={id}
        type={type}
        placeholder={placeholder}
        autoComplete={autoComplete}
        enterKeyHint={enterKeyHint}
        inputMode={inputMode}
        spellCheck={spellCheck}
        maxLength={maxLength}
        pattern={pattern}
        autoFocus={autoFocus}
        required={required}
        data-cy={dataCy}
        className={inputClassName}
        isValid={Boolean(isTouched && !error)}
        isInvalid={Boolean(error)}
        aria-invalid={error ? 'true' : 'false'}
        aria-describedby={buildDescribedBy(hintId, errorId, hasError)}
        {...register(name, rules)}
      />
      <AuthFieldError id={errorId} message={error?.message} />
    </Form.Group>
  );
};

interface IAuthPasswordFieldProps extends IBaseAuthFieldProps {
  toggleDataCy?: string;
}

export const AuthPasswordField = ({
  id,
  name,
  label,
  placeholder,
  hint,
  autoComplete,
  enterKeyHint,
  required,
  dataCy,
  toggleDataCy,
  register,
  rules,
  error,
  isTouched,
}: IAuthPasswordFieldProps) => {
  const [showPassword, setShowPassword] = useState(false);
  const hintId = hint ? `${id}-hint` : undefined;
  const errorId = `${id}-error`;
  const hasError = Boolean(error?.message);
  const groupStateClass = error ? ' loyalty-password-group--invalid' : isTouched ? ' loyalty-password-group--valid' : '';

  return (
    <Form.Group className="loyalty-auth-field">
      <Form.Label id={`${id}-label`} htmlFor={id} className="loyalty-auth-label">
        {label}
      </Form.Label>
      {hint ? (
        <div id={hintId} className="loyalty-auth-hint">
          {hint}
        </div>
      ) : null}
      <InputGroup className={`loyalty-password-group${groupStateClass}`}>
        <Form.Control
          id={id}
          type={showPassword ? 'text' : 'password'}
          placeholder={placeholder}
          autoComplete={autoComplete}
          enterKeyHint={enterKeyHint}
          required={required}
          data-cy={dataCy}
          isValid={Boolean(isTouched && !error)}
          isInvalid={Boolean(error)}
          aria-invalid={error ? 'true' : 'false'}
          aria-describedby={buildDescribedBy(hintId, errorId, hasError)}
          {...register(name, rules)}
        />
        <Button
          variant="link"
          type="button"
          className="loyalty-password-toggle"
          aria-pressed={showPassword}
          aria-label={showPassword ? 'Hide password' : 'Show password'}
          data-cy={toggleDataCy}
          onClick={() => setShowPassword(prev => !prev)}
        >
          <FontAwesomeIcon icon={showPassword ? faEyeSlash : faEye} aria-hidden="true" />
        </Button>
      </InputGroup>
      <AuthFieldError id={errorId} message={error?.message} />
    </Form.Group>
  );
};
