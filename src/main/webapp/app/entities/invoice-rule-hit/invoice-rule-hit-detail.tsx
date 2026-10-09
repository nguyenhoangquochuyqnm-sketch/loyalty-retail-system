import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './invoice-rule-hit.reducer';

export const InvoiceRuleHitDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const invoiceRuleHitEntity = useAppSelector(state => state.invoiceRuleHit.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="invoiceRuleHitDetailsHeading">
          <Translate contentKey="loyaltySystemApp.invoiceRuleHit.detail.title">InvoiceRuleHit</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{invoiceRuleHitEntity.id}</dd>
          <dt>
            <span id="matchedAmount">
              <Translate contentKey="loyaltySystemApp.invoiceRuleHit.matchedAmount">Matched Amount</Translate>
            </span>
          </dt>
          <dd>{invoiceRuleHitEntity.matchedAmount}</dd>
          <dt>
            <span id="rawPoints">
              <Translate contentKey="loyaltySystemApp.invoiceRuleHit.rawPoints">Raw Points</Translate>
            </span>
          </dt>
          <dd>{invoiceRuleHitEntity.rawPoints}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.invoiceRuleHit.invoice">Invoice</Translate>
          </dt>
          <dd>{invoiceRuleHitEntity.invoice ? invoiceRuleHitEntity.invoice.invoiceNo : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.invoiceRuleHit.rule">Rule</Translate>
          </dt>
          <dd>{invoiceRuleHitEntity.rule ? invoiceRuleHitEntity.rule.name : ''}</dd>
        </dl>
        <Button as={Link as any} to="/invoice-rule-hit" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/invoice-rule-hit/${invoiceRuleHitEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default InvoiceRuleHitDetail;
