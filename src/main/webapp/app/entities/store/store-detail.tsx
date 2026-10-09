import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './store.reducer';

export const StoreDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const storeEntity = useAppSelector(state => state.store.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="storeDetailsHeading">
          <Translate contentKey="loyaltySystemApp.store.detail.title">Store</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{storeEntity.id}</dd>
          <dt>
            <span id="name">
              <Translate contentKey="loyaltySystemApp.store.name">Name</Translate>
            </span>
          </dt>
          <dd>{storeEntity.name}</dd>
          <dt>
            <span id="address">
              <Translate contentKey="loyaltySystemApp.store.address">Address</Translate>
            </span>
          </dt>
          <dd>{storeEntity.address}</dd>
          <dt>
            <span id="phone">
              <Translate contentKey="loyaltySystemApp.store.phone">Phone</Translate>
            </span>
          </dt>
          <dd>{storeEntity.phone}</dd>
          <dt>
            <span id="status">
              <Translate contentKey="loyaltySystemApp.store.status">Status</Translate>
            </span>
          </dt>
          <dd>{storeEntity.status}</dd>
          <dt>
            <span id="createdAt">
              <Translate contentKey="loyaltySystemApp.store.createdAt">Created At</Translate>
            </span>
          </dt>
          <dd>{storeEntity.createdAt ? <TextFormat value={storeEntity.createdAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
        </dl>
        <Button as={Link as any} to="/store" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/store/${storeEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default StoreDetail;
