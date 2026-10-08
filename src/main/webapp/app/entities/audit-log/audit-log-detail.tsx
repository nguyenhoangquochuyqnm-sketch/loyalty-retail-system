import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './audit-log.reducer';

export const AuditLogDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const auditLogEntity = useAppSelector(state => state.auditLog.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="auditLogDetailsHeading">
          <Translate contentKey="loyaltySystemApp.auditLog.detail.title">AuditLog</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{auditLogEntity.id}</dd>
          <dt>
            <span id="action">
              <Translate contentKey="loyaltySystemApp.auditLog.action">Action</Translate>
            </span>
          </dt>
          <dd>{auditLogEntity.action}</dd>
          <dt>
            <span id="reason">
              <Translate contentKey="loyaltySystemApp.auditLog.reason">Reason</Translate>
            </span>
          </dt>
          <dd>{auditLogEntity.reason}</dd>
          <dt>
            <span id="entityType">
              <Translate contentKey="loyaltySystemApp.auditLog.entityType">Entity Type</Translate>
            </span>
          </dt>
          <dd>{auditLogEntity.entityType}</dd>
          <dt>
            <span id="entityId">
              <Translate contentKey="loyaltySystemApp.auditLog.entityId">Entity Id</Translate>
            </span>
          </dt>
          <dd>{auditLogEntity.entityId}</dd>
          <dt>
            <span id="oldValue">
              <Translate contentKey="loyaltySystemApp.auditLog.oldValue">Old Value</Translate>
            </span>
          </dt>
          <dd>{auditLogEntity.oldValue}</dd>
          <dt>
            <span id="newValue">
              <Translate contentKey="loyaltySystemApp.auditLog.newValue">New Value</Translate>
            </span>
          </dt>
          <dd>{auditLogEntity.newValue}</dd>
          <dt>
            <span id="createdAt">
              <Translate contentKey="loyaltySystemApp.auditLog.createdAt">Created At</Translate>
            </span>
          </dt>
          <dd>{auditLogEntity.createdAt ? <TextFormat value={auditLogEntity.createdAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.auditLog.actor">Actor</Translate>
          </dt>
          <dd>{auditLogEntity.actor ? auditLogEntity.actor.email : ''}</dd>
        </dl>
        <Button as={Link as any} to="/audit-log" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/audit-log/${auditLogEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default AuditLogDetail;
