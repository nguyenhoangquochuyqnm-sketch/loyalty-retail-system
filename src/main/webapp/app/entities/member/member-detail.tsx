import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './member.reducer';

export const MemberDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const memberEntity = useAppSelector(state => state.member.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="memberDetailsHeading">
          <Translate contentKey="loyaltySystemApp.member.detail.title">Member</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{memberEntity.id}</dd>
          <dt>
            <span id="qrCode">
              <Translate contentKey="loyaltySystemApp.member.qrCode">Qr Code</Translate>
            </span>
          </dt>
          <dd>{memberEntity.qrCode}</dd>
          <dt>
            <span id="tierChangedAt">
              <Translate contentKey="loyaltySystemApp.member.tierChangedAt">Tier Changed At</Translate>
            </span>
          </dt>
          <dd>
            {memberEntity.tierChangedAt ? <TextFormat value={memberEntity.tierChangedAt} type="date" format={APP_DATE_FORMAT} /> : null}
          </dd>
          <dt>
            <span id="createdAt">
              <Translate contentKey="loyaltySystemApp.member.createdAt">Created At</Translate>
            </span>
          </dt>
          <dd>{memberEntity.createdAt ? <TextFormat value={memberEntity.createdAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.member.user">User</Translate>
          </dt>
          <dd>{memberEntity.user ? memberEntity.user.email : ''}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.member.tier">Tier</Translate>
          </dt>
          <dd>{memberEntity.tier ? memberEntity.tier.name : ''}</dd>
        </dl>
        <Button as={Link as any} to="/member" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/member/${memberEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default MemberDetail;
