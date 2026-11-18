import React, { useEffect, useRef, useState } from 'react';
import { Alert, Button, Form, InputGroup } from 'react-bootstrap';

import { faCamera, faQrcode } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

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
const UNAVAILABLE_SCANNER_MESSAGE =
  'Camera QR scanner is unavailable in this browser or permission was denied. Enter or paste the member QR code below.';

export const QrScannerModal = ({ open, onClose, onDetected }: QrScannerModalProps) => {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const onDetectedRef = useRef(onDetected);

  const [manualQr, setManualQr] = useState('');
  const [cameraActive, setCameraActive] = useState(false);
  const [cameraStatus, setCameraStatus] = useState<string | null>(null);

  useEffect(() => {
    onDetectedRef.current = onDetected;
  }, [onDetected]);

  useEffect(() => {
    if (!open) {
      setCameraActive(false);
      return undefined;
    }

    setManualQr('');
    setCameraStatus(null);

    const DetectorCtor = (globalThis as unknown as { BarcodeDetector?: BarcodeDetectorConstructor }).BarcodeDetector;
    const hasMediaDevices = typeof navigator !== 'undefined' && typeof navigator.mediaDevices?.getUserMedia === 'function';

    if (!hasMediaDevices || typeof DetectorCtor !== 'function') {
      setCameraActive(false);
      setCameraStatus(UNAVAILABLE_SCANNER_MESSAGE);
      return undefined;
    }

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
        videoRef.current.srcObject = null;
      }
      setCameraActive(false);
    };

    const startScanner = async () => {
      try {
        const detector = new DetectorCtor({ formats: ['qr_code'] });
        const stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } });

        if (cancelled) {
          stream.getTracks().forEach(track => track.stop());
          return;
        }

        activeStream = stream;
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
          void videoRef.current.play().catch(() => undefined);
        }
        setCameraActive(true);
        setCameraStatus('Point the camera at the customer QR pass...');

        pollTimer = window.setInterval(() => {
          const videoEl = videoRef.current;
          if (!videoEl || isDetecting || videoEl.readyState < 2) {
            return;
          }
          isDetecting = true;
          void detector
            .detect(videoEl)
            .then(results => {
              if (cancelled) {
                return;
              }
              const firstCode = results.find(item => typeof item.rawValue === 'string' && item.rawValue.trim().length > 0);
              const detectedValue = firstCode?.rawValue?.trim();
              if (detectedValue) {
                stopScannerResources();
                onDetectedRef.current(detectedValue);
              }
            })
            .catch(() => undefined)
            .finally(() => {
              isDetecting = false;
            });
        }, 250);
      } catch {
        if (!cancelled) {
          stopScannerResources();
          setCameraStatus(UNAVAILABLE_SCANNER_MESSAGE);
        }
      }
    };

    void startScanner();

    return () => {
      cancelled = true;
      stopScannerResources();
    };
  }, [open]);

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
        <Button variant="outline-secondary" type="button" onClick={onClose}>
          Close
        </Button>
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
