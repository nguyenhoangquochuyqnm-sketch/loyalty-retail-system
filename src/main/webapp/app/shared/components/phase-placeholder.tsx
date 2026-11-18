import React from 'react';
import { Alert, Card } from 'react-bootstrap';

export interface PhasePlaceholderProps {
  title: string;
  phase: string;
  description: string;
}

export const PhasePlaceholder = ({ title, phase, description }: PhasePlaceholderProps) => (
  <Card className="shadow-sm" data-cy="phasePlaceholder">
    <Card.Body>
      <h1 className="h4 mb-2">{title}</h1>
      <Alert variant="info" className="mb-0">
        <strong>{phase}:</strong> {description}
      </Alert>
    </Card.Body>
  </Card>
);

export default PhasePlaceholder;
