import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './system-config.reducer';

export const SystemConfigDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const systemConfigEntity = useAppSelector(state => state.systemConfig.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="systemConfigDetailsHeading">
          <Translate contentKey="loyaltySystemApp.systemConfig.detail.title">SystemConfig</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{systemConfigEntity.id}</dd>
          <dt>
            <span id="configKey">
              <Translate contentKey="loyaltySystemApp.systemConfig.configKey">Config Key</Translate>
            </span>
          </dt>
          <dd>{systemConfigEntity.configKey}</dd>
          <dt>
            <span id="configValue">
              <Translate contentKey="loyaltySystemApp.systemConfig.configValue">Config Value</Translate>
            </span>
          </dt>
          <dd>{systemConfigEntity.configValue}</dd>
          <dt>
            <span id="updatedAt">
              <Translate contentKey="loyaltySystemApp.systemConfig.updatedAt">Updated At</Translate>
            </span>
          </dt>
          <dd>
            {systemConfigEntity.updatedAt ? <TextFormat value={systemConfigEntity.updatedAt} type="date" format={APP_DATE_FORMAT} /> : null}
          </dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.systemConfig.updatedBy">Updated By</Translate>
          </dt>
          <dd>{systemConfigEntity.updatedBy ? systemConfigEntity.updatedBy.email : ''}</dd>
        </dl>
        <Button as={Link as any} to="/system-config" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/system-config/${systemConfigEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default SystemConfigDetail;
