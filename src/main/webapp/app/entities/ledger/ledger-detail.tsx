import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './ledger.reducer';

export const LedgerDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const ledgerEntity = useAppSelector(state => state.ledger.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="ledgerDetailsHeading">
          <Translate contentKey="loyaltySystemApp.ledger.detail.title">Ledger</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{ledgerEntity.id}</dd>
          <dt>
            <span id="entryType">
              <Translate contentKey="loyaltySystemApp.ledger.entryType">Entry Type</Translate>
            </span>
          </dt>
          <dd>{ledgerEntity.entryType}</dd>
          <dt>
            <span id="pointsDelta">
              <Translate contentKey="loyaltySystemApp.ledger.pointsDelta">Points Delta</Translate>
            </span>
          </dt>
          <dd>{ledgerEntity.pointsDelta}</dd>
          <dt>
            <span id="expiresAt">
              <Translate contentKey="loyaltySystemApp.ledger.expiresAt">Expires At</Translate>
            </span>
          </dt>
          <dd>{ledgerEntity.expiresAt ? <TextFormat value={ledgerEntity.expiresAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <span id="createdAt">
              <Translate contentKey="loyaltySystemApp.ledger.createdAt">Created At</Translate>
            </span>
          </dt>
          <dd>{ledgerEntity.createdAt ? <TextFormat value={ledgerEntity.createdAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.ledger.wallet">Wallet</Translate>
          </dt>
          <dd>{ledgerEntity.wallet ? ledgerEntity.wallet.id : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.ledger.invoice">Invoice</Translate>
          </dt>
          <dd>{ledgerEntity.invoice ? ledgerEntity.invoice.invoiceNo : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.ledger.voucher">Voucher</Translate>
          </dt>
          <dd>{ledgerEntity.voucher ? ledgerEntity.voucher.code : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.ledger.referenceLedger">Reference Ledger</Translate>
          </dt>
          <dd>{ledgerEntity.referenceLedger ? ledgerEntity.referenceLedger.id : ''}</dd>
        </dl>
        <Button as={Link as any} to="/ledger" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/ledger/${ledgerEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default LedgerDetail;
