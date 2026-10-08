import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { Link, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './otp-verification.reducer';

export const OtpVerificationDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id!));
  }, []);

  const otpVerificationEntity = useAppSelector(state => state.otpVerification.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="otpVerificationDetailsHeading">
          <Translate contentKey="loyaltySystemApp.otpVerification.detail.title">OtpVerification</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{otpVerificationEntity.id}</dd>
          <dt>
            <span id="email">
              <Translate contentKey="loyaltySystemApp.otpVerification.email">Email</Translate>
            </span>
          </dt>
          <dd>{otpVerificationEntity.email}</dd>
          <dt>
            <span id="name">
              <Translate contentKey="loyaltySystemApp.otpVerification.name">Name</Translate>
            </span>
          </dt>
          <dd>{otpVerificationEntity.name}</dd>
          <dt>
            <span id="passwordHash">
              <Translate contentKey="loyaltySystemApp.otpVerification.passwordHash">Password Hash</Translate>
            </span>
          </dt>
          <dd>{otpVerificationEntity.passwordHash}</dd>
          <dt>
            <span id="otpHash">
              <Translate contentKey="loyaltySystemApp.otpVerification.otpHash">Otp Hash</Translate>
            </span>
          </dt>
          <dd>{otpVerificationEntity.otpHash}</dd>
          <dt>
            <span id="attempts">
              <Translate contentKey="loyaltySystemApp.otpVerification.attempts">Attempts</Translate>
            </span>
          </dt>
          <dd>{otpVerificationEntity.attempts}</dd>
          <dt>
            <span id="expiresAt">
              <Translate contentKey="loyaltySystemApp.otpVerification.expiresAt">Expires At</Translate>
            </span>
          </dt>
          <dd>
            {otpVerificationEntity.expiresAt ? (
              <TextFormat value={otpVerificationEntity.expiresAt} type="date" format={APP_DATE_FORMAT} />
            ) : null}
          </dd>
          <dt>
            <span id="consumedAt">
              <Translate contentKey="loyaltySystemApp.otpVerification.consumedAt">Consumed At</Translate>
            </span>
          </dt>
          <dd>
            {otpVerificationEntity.consumedAt ? (
              <TextFormat value={otpVerificationEntity.consumedAt} type="date" format={APP_DATE_FORMAT} />
            ) : null}
          </dd>
        </dl>
        <Button as={Link as any} to="/otp-verification" replace variant="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button as={Link as any} to={`/otp-verification/${otpVerificationEntity.id}/edit`} replace variant="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default OtpVerificationDetail;
