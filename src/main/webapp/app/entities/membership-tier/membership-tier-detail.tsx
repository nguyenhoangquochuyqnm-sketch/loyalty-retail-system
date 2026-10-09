import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './membership-tier.reducer';

export const MembershipTierDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const membershipTierEntity = useAppSelector(state => state.membershipTier.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="membershipTierDetailsHeading">
          <Translate contentKey="loyaltySystemApp.membershipTier.detail.title">MembershipTier</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{membershipTierEntity.id}</dd>
          <dt>
            <span id="name">
              <Translate contentKey="loyaltySystemApp.membershipTier.name">Name</Translate>
            </span>
          </dt>
          <dd>{membershipTierEntity.name}</dd>
          <dt>
            <span id="rankOrder">
              <Translate contentKey="loyaltySystemApp.membershipTier.rankOrder">Rank Order</Translate>
            </span>
          </dt>
          <dd>{membershipTierEntity.rankOrder}</dd>
          <dt>
            <span id="threshold">
              <Translate contentKey="loyaltySystemApp.membershipTier.threshold">Threshold</Translate>
            </span>
          </dt>
          <dd>{membershipTierEntity.threshold}</dd>
          <dt>
            <span id="pointMultiplier">
              <Translate contentKey="loyaltySystemApp.membershipTier.pointMultiplier">Point Multiplier</Translate>
            </span>
          </dt>
          <dd>{membershipTierEntity.pointMultiplier}</dd>
          <dt>
            <span id="evaluationMonths">
              <Translate contentKey="loyaltySystemApp.membershipTier.evaluationMonths">Evaluation Months</Translate>
            </span>
          </dt>
          <dd>{membershipTierEntity.evaluationMonths}</dd>
          <dt>
            <span id="benefits">
              <Translate contentKey="loyaltySystemApp.membershipTier.benefits">Benefits</Translate>
            </span>
          </dt>
          <dd>{membershipTierEntity.benefits}</dd>
          <dt>
            <span id="isActive">
              <Translate contentKey="loyaltySystemApp.membershipTier.isActive">Is Active</Translate>
            </span>
          </dt>
          <dd>{membershipTierEntity.isActive ? 'true' : 'false'}</dd>
          <dt>
            <span id="version">
              <Translate contentKey="loyaltySystemApp.membershipTier.version">Version</Translate>
            </span>
          </dt>
          <dd>{membershipTierEntity.version}</dd>
        </dl>
        <Button as={Link as any} to="/membership-tier" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/membership-tier/${membershipTierEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default MembershipTierDetail;
