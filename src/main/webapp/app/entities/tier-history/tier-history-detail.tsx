import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './tier-history.reducer';

export const TierHistoryDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const tierHistoryEntity = useAppSelector(state => state.tierHistory.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="tierHistoryDetailsHeading">
          <Translate contentKey="loyaltySystemApp.tierHistory.detail.title">TierHistory</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{tierHistoryEntity.id}</dd>
          <dt>
            <span id="reason">
              <Translate contentKey="loyaltySystemApp.tierHistory.reason">Reason</Translate>
            </span>
          </dt>
          <dd>{tierHistoryEntity.reason}</dd>
          <dt>
            <span id="periodSpending">
              <Translate contentKey="loyaltySystemApp.tierHistory.periodSpending">Period Spending</Translate>
            </span>
          </dt>
          <dd>{tierHistoryEntity.periodSpending}</dd>
          <dt>
            <span id="changedAt">
              <Translate contentKey="loyaltySystemApp.tierHistory.changedAt">Changed At</Translate>
            </span>
          </dt>
          <dd>
            {tierHistoryEntity.changedAt ? <TextFormat value={tierHistoryEntity.changedAt} type="date" format={APP_DATE_FORMAT} /> : null}
          </dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.tierHistory.member">Member</Translate>
          </dt>
          <dd>{tierHistoryEntity.member ? tierHistoryEntity.member.qrCode : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.tierHistory.fromTier">From Tier</Translate>
          </dt>
          <dd>{tierHistoryEntity.fromTier ? tierHistoryEntity.fromTier.name : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.tierHistory.toTier">To Tier</Translate>
          </dt>
          <dd>{tierHistoryEntity.toTier ? tierHistoryEntity.toTier.name : ''}</dd>
        </dl>
        <Button as={Link as any} to="/tier-history" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/tier-history/${tierHistoryEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default TierHistoryDetail;
