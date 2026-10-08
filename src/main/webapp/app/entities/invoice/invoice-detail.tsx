import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './invoice.reducer';

export const InvoiceDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const invoiceEntity = useAppSelector(state => state.invoice.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="invoiceDetailsHeading">
          <Translate contentKey="loyaltySystemApp.invoice.detail.title">Invoice</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{invoiceEntity.id}</dd>
          <dt>
            <span id="invoiceNo">
              <Translate contentKey="loyaltySystemApp.invoice.invoiceNo">Invoice No</Translate>
            </span>
          </dt>
          <dd>{invoiceEntity.invoiceNo}</dd>
          <dt>
            <span id="status">
              <Translate contentKey="loyaltySystemApp.invoice.status">Status</Translate>
            </span>
          </dt>
          <dd>{invoiceEntity.status}</dd>
          <dt>
            <span id="grossTotal">
              <Translate contentKey="loyaltySystemApp.invoice.grossTotal">Gross Total</Translate>
            </span>
          </dt>
          <dd>{invoiceEntity.grossTotal}</dd>
          <dt>
            <span id="discountAmount">
              <Translate contentKey="loyaltySystemApp.invoice.discountAmount">Discount Amount</Translate>
            </span>
          </dt>
          <dd>{invoiceEntity.discountAmount}</dd>
          <dt>
            <span id="total">
              <Translate contentKey="loyaltySystemApp.invoice.total">Total</Translate>
            </span>
          </dt>
          <dd>{invoiceEntity.total}</dd>
          <dt>
            <span id="multiplierSnapshot">
              <Translate contentKey="loyaltySystemApp.invoice.multiplierSnapshot">Multiplier Snapshot</Translate>
            </span>
          </dt>
          <dd>{invoiceEntity.multiplierSnapshot}</dd>
          <dt>
            <span id="createdAt">
              <Translate contentKey="loyaltySystemApp.invoice.createdAt">Created At</Translate>
            </span>
          </dt>
          <dd>{invoiceEntity.createdAt ? <TextFormat value={invoiceEntity.createdAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <span id="paidAt">
              <Translate contentKey="loyaltySystemApp.invoice.paidAt">Paid At</Translate>
            </span>
          </dt>
          <dd>{invoiceEntity.paidAt ? <TextFormat value={invoiceEntity.paidAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.invoice.member">Member</Translate>
          </dt>
          <dd>{invoiceEntity.member ? invoiceEntity.member.qrCode : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.invoice.store">Store</Translate>
          </dt>
          <dd>{invoiceEntity.store ? invoiceEntity.store.name : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.invoice.cashier">Cashier</Translate>
          </dt>
          <dd>{invoiceEntity.cashier ? invoiceEntity.cashier.email : ''}</dd>
        </dl>
        <Button as={Link as any} to="/invoice" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/invoice/${invoiceEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default InvoiceDetail;
