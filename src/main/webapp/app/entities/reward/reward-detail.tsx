import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './reward.reducer';

export const RewardDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const rewardEntity = useAppSelector(state => state.reward.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="rewardDetailsHeading">
          <Translate contentKey="loyaltySystemApp.reward.detail.title">Reward</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.id}</dd>
          <dt>
            <span id="name">
              <Translate contentKey="loyaltySystemApp.reward.name">Name</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.name}</dd>
          <dt>
            <span id="description">
              <Translate contentKey="loyaltySystemApp.reward.description">Description</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.description}</dd>
          <dt>
            <span id="discountType">
              <Translate contentKey="loyaltySystemApp.reward.discountType">Discount Type</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.discountType}</dd>
          <dt>
            <span id="discountValue">
              <Translate contentKey="loyaltySystemApp.reward.discountValue">Discount Value</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.discountValue}</dd>
          <dt>
            <span id="minInvoiceAmount">
              <Translate contentKey="loyaltySystemApp.reward.minInvoiceAmount">Min Invoice Amount</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.minInvoiceAmount}</dd>
          <dt>
            <span id="pointsRequired">
              <Translate contentKey="loyaltySystemApp.reward.pointsRequired">Points Required</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.pointsRequired}</dd>
          <dt>
            <span id="stockQuantity">
              <Translate contentKey="loyaltySystemApp.reward.stockQuantity">Stock Quantity</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.stockQuantity}</dd>
          <dt>
            <span id="validityDays">
              <Translate contentKey="loyaltySystemApp.reward.validityDays">Validity Days</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.validityDays}</dd>
          <dt>
            <span id="status">
              <Translate contentKey="loyaltySystemApp.reward.status">Status</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.status}</dd>
          <dt>
            <span id="version">
              <Translate contentKey="loyaltySystemApp.reward.version">Version</Translate>
            </span>
          </dt>
          <dd>{rewardEntity.version}</dd>
        </dl>
        <Button as={Link as any} to="/reward" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/reward/${rewardEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default RewardDetail;
