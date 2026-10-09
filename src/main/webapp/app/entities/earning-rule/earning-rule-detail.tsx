import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_LOCAL_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './earning-rule.reducer';

export const EarningRuleDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const earningRuleEntity = useAppSelector(state => state.earningRule.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="earningRuleDetailsHeading">
          <Translate contentKey="loyaltySystemApp.earningRule.detail.title">EarningRule</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{earningRuleEntity.id}</dd>
          <dt>
            <span id="name">
              <Translate contentKey="loyaltySystemApp.earningRule.name">Name</Translate>
            </span>
          </dt>
          <dd>{earningRuleEntity.name}</dd>
          <dt>
            <span id="amountPerPoint">
              <Translate contentKey="loyaltySystemApp.earningRule.amountPerPoint">Amount Per Point</Translate>
            </span>
          </dt>
          <dd>{earningRuleEntity.amountPerPoint}</dd>
          <dt>
            <span id="timeFrom">
              <Translate contentKey="loyaltySystemApp.earningRule.timeFrom">Time From</Translate>
            </span>
          </dt>
          <dd>{earningRuleEntity.timeFrom}</dd>
          <dt>
            <span id="timeTo">
              <Translate contentKey="loyaltySystemApp.earningRule.timeTo">Time To</Translate>
            </span>
          </dt>
          <dd>{earningRuleEntity.timeTo}</dd>
          <dt>
            <span id="validFrom">
              <Translate contentKey="loyaltySystemApp.earningRule.validFrom">Valid From</Translate>
            </span>
          </dt>
          <dd>
            {earningRuleEntity.validFrom ? (
              <TextFormat value={earningRuleEntity.validFrom} type="date" format={APP_LOCAL_DATE_FORMAT} />
            ) : null}
          </dd>
          <dt>
            <span id="validTo">
              <Translate contentKey="loyaltySystemApp.earningRule.validTo">Valid To</Translate>
            </span>
          </dt>
          <dd>
            {earningRuleEntity.validTo ? <TextFormat value={earningRuleEntity.validTo} type="date" format={APP_LOCAL_DATE_FORMAT} /> : null}
          </dd>
          <dt>
            <span id="status">
              <Translate contentKey="loyaltySystemApp.earningRule.status">Status</Translate>
            </span>
          </dt>
          <dd>{earningRuleEntity.status}</dd>
          <dt>
            <span id="version">
              <Translate contentKey="loyaltySystemApp.earningRule.version">Version</Translate>
            </span>
          </dt>
          <dd>{earningRuleEntity.version}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.earningRule.category">Category</Translate>
          </dt>
          <dd>{earningRuleEntity.category ? earningRuleEntity.category.name : ''}</dd>
        </dl>
        <Button as={Link as any} to="/earning-rule" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/earning-rule/${earningRuleEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default EarningRuleDetail;
