import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './user-account.reducer';

export const UserAccountDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const userAccountEntity = useAppSelector(state => state.userAccount.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="userAccountDetailsHeading">
          <Translate contentKey="loyaltySystemApp.userAccount.detail.title">UserAccount</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{userAccountEntity.id}</dd>
          <dt>
            <span id="email">
              <Translate contentKey="loyaltySystemApp.userAccount.email">Email</Translate>
            </span>
          </dt>
          <dd>{userAccountEntity.email}</dd>
          <dt>
            <span id="passwordHash">
              <Translate contentKey="loyaltySystemApp.userAccount.passwordHash">Password Hash</Translate>
            </span>
          </dt>
          <dd>{userAccountEntity.passwordHash}</dd>
          <dt>
            <span id="name">
              <Translate contentKey="loyaltySystemApp.userAccount.name">Name</Translate>
            </span>
          </dt>
          <dd>{userAccountEntity.name}</dd>
          <dt>
            <span id="role">
              <Translate contentKey="loyaltySystemApp.userAccount.role">Role</Translate>
            </span>
          </dt>
          <dd>{userAccountEntity.role}</dd>
          <dt>
            <span id="status">
              <Translate contentKey="loyaltySystemApp.userAccount.status">Status</Translate>
            </span>
          </dt>
          <dd>{userAccountEntity.status}</dd>
          <dt>
            <span id="emailVerified">
              <Translate contentKey="loyaltySystemApp.userAccount.emailVerified">Email Verified</Translate>
            </span>
          </dt>
          <dd>{userAccountEntity.emailVerified ? 'true' : 'false'}</dd>
          <dt>
            <span id="createdAt">
              <Translate contentKey="loyaltySystemApp.userAccount.createdAt">Created At</Translate>
            </span>
          </dt>
          <dd>
            {userAccountEntity.createdAt ? <TextFormat value={userAccountEntity.createdAt} type="date" format={APP_DATE_FORMAT} /> : null}
          </dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.userAccount.store">Store</Translate>
          </dt>
          <dd>{userAccountEntity.store ? userAccountEntity.store.name : ''}</dd>
        </dl>
        <Button as={Link as any} to="/user-account" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/user-account/${userAccountEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default UserAccountDetail;
