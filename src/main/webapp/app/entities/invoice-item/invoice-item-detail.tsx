import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './invoice-item.reducer';

export const InvoiceItemDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const invoiceItemEntity = useAppSelector(state => state.invoiceItem.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="invoiceItemDetailsHeading">
          <Translate contentKey="loyaltySystemApp.invoiceItem.detail.title">InvoiceItem</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{invoiceItemEntity.id}</dd>
          <dt>
            <span id="productName">
              <Translate contentKey="loyaltySystemApp.invoiceItem.productName">Product Name</Translate>
            </span>
          </dt>
          <dd>{invoiceItemEntity.productName}</dd>
          <dt>
            <span id="categoryName">
              <Translate contentKey="loyaltySystemApp.invoiceItem.categoryName">Category Name</Translate>
            </span>
          </dt>
          <dd>{invoiceItemEntity.categoryName}</dd>
          <dt>
            <span id="unitPrice">
              <Translate contentKey="loyaltySystemApp.invoiceItem.unitPrice">Unit Price</Translate>
            </span>
          </dt>
          <dd>{invoiceItemEntity.unitPrice}</dd>
          <dt>
            <span id="quantity">
              <Translate contentKey="loyaltySystemApp.invoiceItem.quantity">Quantity</Translate>
            </span>
          </dt>
          <dd>{invoiceItemEntity.quantity}</dd>
          <dt>
            <span id="lineTotal">
              <Translate contentKey="loyaltySystemApp.invoiceItem.lineTotal">Line Total</Translate>
            </span>
          </dt>
          <dd>{invoiceItemEntity.lineTotal}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.invoiceItem.invoice">Invoice</Translate>
          </dt>
          <dd>{invoiceItemEntity.invoice ? invoiceItemEntity.invoice.invoiceNo : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.invoiceItem.product">Product</Translate>
          </dt>
          <dd>{invoiceItemEntity.product ? invoiceItemEntity.product.code : ''}</dd>
        </dl>
        <Button as={Link as any} to="/invoice-item" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/invoice-item/${invoiceItemEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default InvoiceItemDetail;
