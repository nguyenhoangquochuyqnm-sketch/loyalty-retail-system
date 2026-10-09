import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './voucher.reducer';

export const VoucherDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const voucherEntity = useAppSelector(state => state.voucher.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="voucherDetailsHeading">
          <Translate contentKey="loyaltySystemApp.voucher.detail.title">Voucher</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.id}</dd>
          <dt>
            <span id="code">
              <Translate contentKey="loyaltySystemApp.voucher.code">Code</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.code}</dd>
          <dt>
            <span id="discountType">
              <Translate contentKey="loyaltySystemApp.voucher.discountType">Discount Type</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.discountType}</dd>
          <dt>
            <span id="discountValue">
              <Translate contentKey="loyaltySystemApp.voucher.discountValue">Discount Value</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.discountValue}</dd>
          <dt>
            <span id="minInvoiceAmount">
              <Translate contentKey="loyaltySystemApp.voucher.minInvoiceAmount">Min Invoice Amount</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.minInvoiceAmount}</dd>
          <dt>
            <span id="status">
              <Translate contentKey="loyaltySystemApp.voucher.status">Status</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.status}</dd>
          <dt>
            <span id="issuedAt">
              <Translate contentKey="loyaltySystemApp.voucher.issuedAt">Issued At</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.issuedAt ? <TextFormat value={voucherEntity.issuedAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <span id="expiryDate">
              <Translate contentKey="loyaltySystemApp.voucher.expiryDate">Expiry Date</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.expiryDate ? <TextFormat value={voucherEntity.expiryDate} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <span id="idempotencyKey">
              <Translate contentKey="loyaltySystemApp.voucher.idempotencyKey">Idempotency Key</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.idempotencyKey}</dd>
          <dt>
            <span id="lockedAt">
              <Translate contentKey="loyaltySystemApp.voucher.lockedAt">Locked At</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.lockedAt ? <TextFormat value={voucherEntity.lockedAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <span id="lockExpiresAt">
              <Translate contentKey="loyaltySystemApp.voucher.lockExpiresAt">Lock Expires At</Translate>
            </span>
          </dt>
          <dd>
            {voucherEntity.lockExpiresAt ? <TextFormat value={voucherEntity.lockExpiresAt} type="date" format={APP_DATE_FORMAT} /> : null}
          </dd>
          <dt>
            <span id="usedAt">
              <Translate contentKey="loyaltySystemApp.voucher.usedAt">Used At</Translate>
            </span>
          </dt>
          <dd>{voucherEntity.usedAt ? <TextFormat value={voucherEntity.usedAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.voucher.reward">Reward</Translate>
          </dt>
          <dd>{voucherEntity.reward ? voucherEntity.reward.name : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.voucher.member">Member</Translate>
          </dt>
          <dd>{voucherEntity.member ? voucherEntity.member.qrCode : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.voucher.invoice">Invoice</Translate>
          </dt>
          <dd>{voucherEntity.invoice ? voucherEntity.invoice.invoiceNo : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.voucher.cancelledBy">Cancelled By</Translate>
          </dt>
          <dd>{voucherEntity.cancelledBy ? voucherEntity.cancelledBy.email : ''}</dd>
        </dl>
        <Button as={Link as any} to="/voucher" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/voucher/${voucherEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default VoucherDetail;
