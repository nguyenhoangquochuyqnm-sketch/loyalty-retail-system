import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './ledger-allocation.reducer';

export const LedgerAllocationDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const ledgerAllocationEntity = useAppSelector(state => state.ledgerAllocation.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="ledgerAllocationDetailsHeading">
          <Translate contentKey="loyaltySystemApp.ledgerAllocation.detail.title">LedgerAllocation</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{ledgerAllocationEntity.id}</dd>
          <dt>
            <span id="points">
              <Translate contentKey="loyaltySystemApp.ledgerAllocation.points">Points</Translate>
            </span>
          </dt>
          <dd>{ledgerAllocationEntity.points}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.ledgerAllocation.spendLedger">Spend Ledger</Translate>
          </dt>
          <dd>{ledgerAllocationEntity.spendLedger ? ledgerAllocationEntity.spendLedger.id : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.ledgerAllocation.earnLedger">Earn Ledger</Translate>
          </dt>
          <dd>{ledgerAllocationEntity.earnLedger ? ledgerAllocationEntity.earnLedger.id : ''}</dd>
        </dl>
        <Button as={Link as any} to="/ledger-allocation" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/ledger-allocation/${ledgerAllocationEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default LedgerAllocationDetail;
