import React, { useEffect, useRef, useState } from 'react';
import { Alert, Button, Form, InputGroup } from 'react-bootstrap';

import { faCamera, faQrcode, faSync } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import jsQR from 'jsqr';

import NativeModalDialog from 'app/shared/components/modal-dialog';

interface BarcodeDetectionResult {
  rawValue?: string;
}

interface BarcodeDetectorInstance {
  detect: (source: HTMLVideoElement) => Promise<BarcodeDetectionResult[]>;
}

type BarcodeDetectorConstructor = new (options?: { formats?: string[] }) => BarcodeDetectorInstance;

export interface QrScannerModalProps {
  open: boolean;
  onClose: () => void;
  onDetected: (qrCode: string) => void;
}

const DEMO_QR_CODES = ['MEM-000001-QR-CODE'];
const MAX_SCAN_DIMENSION = 720;
const NO_MEDIA_DEVICES_MESSAGE =
  'Camera access is unavailable in this browser context (requires HTTPS or localhost with camera support). Enter or paste the member QR code below.';

const getErrorName = (error: unknown): string => {
  if (error && typeof error === 'object' && 'name' in error) {
    const candidate = (error as { name?: unknown }).name;
    if (typeof candidate === 'string') {
      return candidate;
    }
  }
  return '';
};

const getCameraErrorMessage = (error: unknown): string => {
  const errName = getErrorName(error);
  if (errName === 'NotAllowedError' || errName === 'PermissionDeniedError') {
    return 'Camera permission was denied. Allow camera access in your browser address bar site settings, then click Request Camera (or enter the QR code below).';
  }
  if (errName === 'NotFoundError' || errName === 'DevicesNotFoundError') {
    return 'No camera device was detected on this machine. Connect a webcam or enter the member QR code manually below.';
  }
  if (errName === 'NotReadableError' || errName === 'TrackStartError') {
    return 'Your camera is currently busy in another app. Close the other app and click Request Camera, or enter the code manually below.';
  }
  return 'Unable to start the camera stream. Make sure you are on localhost or HTTPS, click Request Camera to retry, or enter the QR code manually below.';
};

const requestCameraStream = async (): Promise<MediaStream> => {
  try {
    return await navigator.mediaDevices.getUserMedia({ video: { facingMode: { ideal: 'environment' } } });
  } catch (err) {
    const errName = getErrorName(err);
    if (errName === 'OverconstrainedError' || errName === 'NotFoundError') {
      return navigator.mediaDevices.getUserMedia({ video: true });
    }
    throw err;
  }
};

const decodeVideoFrame = async (
  videoEl: HTMLVideoElement,
  canvasEl: HTMLCanvasElement,
  detector: BarcodeDetectorInstance | null,
): Promise<string | null> => {
  if (detector) {
    try {
      const results = await detector.detect(videoEl);
      const hit = results.find(item => typeof item.rawValue === 'string' && item.rawValue.trim().length > 0);
      if (hit?.rawValue) {
        return hit.rawValue.trim();
      }
    } catch {
      // Fall back to jsQR canvas decoding below.
    }
  }

  const width = videoEl.videoWidth;
  const height = videoEl.videoHeight;
  if (!width || !height) {
    return null;
  }

  const scale = Math.min(1, MAX_SCAN_DIMENSION / Math.max(width, height));
  const targetWidth = Math.max(1, Math.round(width * scale));
  const targetHeight = Math.max(1, Math.round(height * scale));
  canvasEl.width = targetWidth;
  canvasEl.height = targetHeight;

  const ctx = canvasEl.getContext('2d', { willReadFrequently: true });
  if (!ctx) {
    return null;
  }

  ctx.drawImage(videoEl, 0, 0, targetWidth, targetHeight);
  const imageData = ctx.getImageData(0, 0, targetWidth, targetHeight);
  const decoded = jsQR(imageData.data, targetWidth, targetHeight, { inversionAttempts: 'attemptBoth' });
  const text = decoded?.data?.trim();
  return text || null;
};

export const QrScannerModal = ({ open, onClose, onDetected }: QrScannerModalProps) => {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const onDetectedRef = useRef(onDetected);

  const [manualQr, setManualQr] = useState('');
  const [cameraActive, setCameraActive] = useState(false);
  const [requestingCamera, setRequestingCamera] = useState(false);
  const [canRequestCamera, setCanRequestCamera] = useState(false);
  const [cameraStatus, setCameraStatus] = useState<string | null>(null);
  const [scanAttempt, setScanAttempt] = useState(0);

  useEffect(() => {
    onDetectedRef.current = onDetected;
  }, [onDetected]);

  useEffect(() => {
    if (open) {
      setManualQr('');
    }
  }, [open]);

  useEffect(() => {
    if (!open) {
      setCameraActive(false);
      setRequestingCamera(false);
      return undefined;
    }

    const hasMediaDevices = typeof navigator !== 'undefined' && typeof navigator.mediaDevices?.getUserMedia === 'function';
    setCanRequestCamera(hasMediaDevices);

    if (!hasMediaDevices) {
      setCameraActive(false);
      setRequestingCamera(false);
      setCameraStatus(NO_MEDIA_DEVICES_MESSAGE);
      return undefined;
    }

    const DetectorCtor = (globalThis as unknown as { BarcodeDetector?: BarcodeDetectorConstructor }).BarcodeDetector;
    const detector = typeof DetectorCtor === 'function' ? new DetectorCtor({ formats: ['qr_code'] }) : null;
    const canvasEl = document.createElement('canvas');

    let cancelled = false;
    let activeStream: MediaStream | null = null;
    let pollTimer: number | null = null;
    let isDetecting = false;

    const stopScannerResources = () => {
      if (pollTimer !== null) {
        window.clearInterval(pollTimer);
        pollTimer = null;
      }
      if (activeStream) {
        activeStream.getTracks().forEach(track => track.stop());
        activeStream = null;
      }
      if (videoRef.current) {
        try {
          videoRef.current.srcObject = null;
        } catch {
          // Ignore synthetic DOM media property restrictions.
        }
      }
      setCameraActive(false);
      setRequestingCamera(false);
    };

    const startScanner = async () => {
      setRequestingCamera(true);
      setCameraStatus('Requesting camera permission... Check your browser prompt to allow camera access.');
      try {
        const stream = await requestCameraStream();

        if (cancelled) {
          stream.getTracks().forEach(track => track.stop());
          return;
        }

        activeStream = stream;
        if (videoRef.current) {
          try {
            videoRef.current.srcObject = stream;
            void Promise.resolve(videoRef.current.play?.()).catch(() => undefined);
          } catch {
            // Ignore synthetic DOM media element errors while stream remains active.
          }
        }
        setRequestingCamera(false);
        setCameraActive(true);
        setCameraStatus('Camera active — hold the customer QR pass steady in front of the lens.');

        pollTimer = window.setInterval(() => {
          const videoEl = videoRef.current;
          if (!videoEl || isDetecting || videoEl.readyState < 2) {
            return;
          }
          isDetecting = true;
          void decodeVideoFrame(videoEl, canvasEl, detector)
            .then(detectedValue => {
              if (!cancelled && detectedValue) {
                stopScannerResources();
                onDetectedRef.current(detectedValue);
              }
            })
            .catch(() => undefined)
            .finally(() => {
              isDetecting = false;
            });
        }, 200);
      } catch (err) {
        if (!cancelled) {
          stopScannerResources();
          setCameraStatus(getCameraErrorMessage(err));
        }
      }
    };

    void startScanner();

    return () => {
      cancelled = true;
      stopScannerResources();
    };
  }, [open, scanAttempt]);

  const handleManualSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const trimmed = manualQr.trim();
    if (!trimmed) {
      return;
    }
    onDetected(trimmed);
  };

  return (
    <NativeModalDialog
      open={open}
      title={
        <span>
          <FontAwesomeIcon icon={faQrcode} className="me-2" aria-hidden="true" />
          Scan Customer QR Pass
        </span>
      }
      onClose={onClose}
      size="md"
      dataCy="qrScannerModal"
      footer={
        <>
          {canRequestCamera && !cameraActive ? (
            <Button
              variant="outline-primary"
              type="button"
              disabled={requestingCamera}
              onClick={() => setScanAttempt(prev => prev + 1)}
              data-cy="qrScannerRequestCameraBtn"
            >
              <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
              {requestingCamera ? 'Requesting Camera...' : 'Request Camera'}
            </Button>
          ) : null}
          <Button variant="outline-secondary" type="button" onClick={onClose}>
            Close
          </Button>
        </>
      }
    >
      <div className="d-flex flex-column gap-3">
        {cameraStatus ? (
          <Alert variant={cameraActive ? 'info' : 'warning'} className="mb-0" data-cy="qrScannerStatus">
            <FontAwesomeIcon icon={faCamera} className="me-2" aria-hidden="true" />
            {cameraStatus}
          </Alert>
        ) : null}

        <div className={cameraActive ? 'd-block' : 'd-none'}>
          <video ref={videoRef} autoPlay playsInline muted className="w-100 rounded border bg-dark" style={{ maxHeight: 280 }} />
        </div>

        <Form onSubmit={handleManualSubmit} className="d-flex flex-column gap-2">
          <Form.Label htmlFor="qr-scanner-manual-input" className="fw-semibold mb-0">
            Manual QR Code Entry
          </Form.Label>
          <InputGroup>
            <Form.Control
              id="qr-scanner-manual-input"
              type="text"
              placeholder="e.g. MEM-000001-QR-CODE"
              value={manualQr}
              onChange={e => setManualQr((e.target as HTMLInputElement).value)}
              data-cy="qrScannerManualInput"
            />
            <Button type="submit" variant="primary" disabled={!manualQr.trim()} data-cy="qrScannerManualSubmit">
              Use QR Code
            </Button>
          </InputGroup>
        </Form>

        <div className="d-flex flex-wrap align-items-center gap-2">
          <span className="text-muted small">Quick sample:</span>
          {DEMO_QR_CODES.map(sampleCode => (
            <Button
              key={sampleCode}
              type="button"
              size="sm"
              variant="outline-secondary"
              onClick={() => setManualQr(sampleCode)}
              data-cy="qrScannerSampleBtn"
            >
              {sampleCode}
            </Button>
          ))}
        </div>
      </div>
    </NativeModalDialog>
  );
};

export default QrScannerModal;
