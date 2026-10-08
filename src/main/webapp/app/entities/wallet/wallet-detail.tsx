import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './wallet.reducer';

export const WalletDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const walletEntity = useAppSelector(state => state.wallet.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="walletDetailsHeading">
          <Translate contentKey="loyaltySystemApp.wallet.detail.title">Wallet</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{walletEntity.id}</dd>
          <dt>
            <span id="balanceCache">
              <Translate contentKey="loyaltySystemApp.wallet.balanceCache">Balance Cache</Translate>
            </span>
          </dt>
          <dd>{walletEntity.balanceCache}</dd>
          <dt>
            <span id="version">
              <Translate contentKey="loyaltySystemApp.wallet.version">Version</Translate>
            </span>
          </dt>
          <dd>{walletEntity.version}</dd>
          <dt>
            <span id="updatedAt">
              <Translate contentKey="loyaltySystemApp.wallet.updatedAt">Updated At</Translate>
            </span>
          </dt>
          <dd>{walletEntity.updatedAt ? <TextFormat value={walletEntity.updatedAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <Translate contentKey="loyaltySystemApp.wallet.member">Member</Translate>
          </dt>
          <dd>{walletEntity.member ? walletEntity.member.qrCode : ''}</dd>
        </dl>
        <Button as={Link as any} to="/wallet" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/wallet/${walletEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default WalletDetail;
