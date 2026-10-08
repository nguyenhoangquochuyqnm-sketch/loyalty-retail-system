import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './idempotency-key.reducer';

export const IdempotencyKeyDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const idempotencyKeyEntity = useAppSelector(state => state.idempotencyKey.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="idempotencyKeyDetailsHeading">
          <Translate contentKey="loyaltySystemApp.idempotencyKey.detail.title">IdempotencyKey</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{idempotencyKeyEntity.id}</dd>
          <dt>
            <span id="idKey">
              <Translate contentKey="loyaltySystemApp.idempotencyKey.idKey">Id Key</Translate>
            </span>
          </dt>
          <dd>{idempotencyKeyEntity.idKey}</dd>
          <dt>
            <span id="responseSnapshot">
              <Translate contentKey="loyaltySystemApp.idempotencyKey.responseSnapshot">Response Snapshot</Translate>
            </span>
          </dt>
          <dd>{idempotencyKeyEntity.responseSnapshot}</dd>
          <dt>
            <span id="createdAt">
              <Translate contentKey="loyaltySystemApp.idempotencyKey.createdAt">Created At</Translate>
            </span>
          </dt>
          <dd>
            {idempotencyKeyEntity.createdAt ? (
              <TextFormat value={idempotencyKeyEntity.createdAt} type="date" format={APP_DATE_FORMAT} />
            ) : null}
          </dd>
          <dt>
            <span id="expiresAt">
              <Translate contentKey="loyaltySystemApp.idempotencyKey.expiresAt">Expires At</Translate>
            </span>
          </dt>
          <dd>
            {idempotencyKeyEntity.expiresAt ? (
              <TextFormat value={idempotencyKeyEntity.expiresAt} type="date" format={APP_DATE_FORMAT} />
            ) : null}
          </dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.idempotencyKey.member">Member</Translate>
          </dt>
          <dd>{idempotencyKeyEntity.member ? idempotencyKeyEntity.member.qrCode : ''}</dd>
        </dl>
        <Button as={Link as any} to="/idempotency-key" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/idempotency-key/${idempotencyKeyEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default IdempotencyKeyDetail;
