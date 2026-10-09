import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './refresh-token.reducer';

export const RefreshTokenDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const refreshTokenEntity = useAppSelector(state => state.refreshToken.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="refreshTokenDetailsHeading">
          <Translate contentKey="loyaltySystemApp.refreshToken.detail.title">RefreshToken</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{refreshTokenEntity.id}</dd>
          <dt>
            <span id="tokenHash">
              <Translate contentKey="loyaltySystemApp.refreshToken.tokenHash">Token Hash</Translate>
            </span>
          </dt>
          <dd>{refreshTokenEntity.tokenHash}</dd>
          <dt>
            <span id="expiresAt">
              <Translate contentKey="loyaltySystemApp.refreshToken.expiresAt">Expires At</Translate>
            </span>
          </dt>
          <dd>
            {refreshTokenEntity.expiresAt ? <TextFormat value={refreshTokenEntity.expiresAt} type="date" format={APP_DATE_FORMAT} /> : null}
          </dd>
          <dt>
            <span id="revokedAt">
              <Translate contentKey="loyaltySystemApp.refreshToken.revokedAt">Revoked At</Translate>
            </span>
          </dt>
          <dd>
            {refreshTokenEntity.revokedAt ? <TextFormat value={refreshTokenEntity.revokedAt} type="date" format={APP_DATE_FORMAT} /> : null}
          </dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.refreshToken.user">User</Translate>
          </dt>
          <dd>{refreshTokenEntity.user ? refreshTokenEntity.user.email : ''}</dd>
        </dl>
        <Button as={Link as any} to="/refresh-token" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/refresh-token/${refreshTokenEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default RefreshTokenDetail;
