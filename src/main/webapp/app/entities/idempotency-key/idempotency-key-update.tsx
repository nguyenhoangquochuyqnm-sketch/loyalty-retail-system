import React, { useEffect } from 'react';
import { Button, Col, FormText, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getMembers } from 'app/entities/member/member.reducer';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './idempotency-key.reducer';

export const IdempotencyKeyUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const members = useAppSelector(state => state.member.entities);
  const idempotencyKeyEntity = useAppSelector(state => state.idempotencyKey.entity);
  const loading = useAppSelector(state => state.idempotencyKey.loading);
  const updating = useAppSelector(state => state.idempotencyKey.updating);
  const updateSuccess = useAppSelector(state => state.idempotencyKey.updateSuccess);

  const handleClose = () => {
    navigate('/idempotency-key');
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getMembers({}));
  }, []);

  useEffect(() => {
    if (updateSuccess) {
      handleClose();
    }
  }, [updateSuccess]);

  const saveEntity = values => {
    if (values.id !== undefined && typeof values.id !== 'number') {
      values.id = Number(values.id);
    }
    values.createdAt = convertDateTimeToServer(values.createdAt);
    values.expiresAt = convertDateTimeToServer(values.expiresAt);

    const entity = {
      ...idempotencyKeyEntity,
      ...values,
      member: members.find(it => it.id.toString() === values.member?.toString()),
    };

    if (isNew) {
      dispatch(createEntity(entity));
    } else {
      dispatch(updateEntity(entity));
    }
  };

  const defaultValues = () =>
    isNew
      ? {
          createdAt: displayDefaultDateTime(),
          expiresAt: displayDefaultDateTime(),
        }
      : {
          ...idempotencyKeyEntity,
          createdAt: convertDateTimeFromServer(idempotencyKeyEntity.createdAt),
          expiresAt: convertDateTimeFromServer(idempotencyKeyEntity.expiresAt),
          member: idempotencyKeyEntity?.member?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.idempotencyKey.home.createOrEditLabel" data-cy="IdempotencyKeyCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.idempotencyKey.home.createOrEditLabel">Create or edit a IdempotencyKey</Translate>
          </h2>
        </Col>
      </Row>
      <Row className="justify-content-center">
        <Col md="8">
          {loading ? (
            <p>Loading...</p>
          ) : (
            <ValidatedForm mode="all" defaultValues={defaultValues()} onSubmit={saveEntity}>
              {!isNew && (
                <ValidatedField
                  name="id"
                  required
                  readOnly
                  id="idempotency-key-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.idempotencyKey.idKey')}
                id="idempotency-key-idKey"
                name="idKey"
                data-cy="idKey"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.idempotencyKey.responseSnapshot')}
                id="idempotency-key-responseSnapshot"
                name="responseSnapshot"
                data-cy="responseSnapshot"
                type="textarea"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.idempotencyKey.createdAt')}
                id="idempotency-key-createdAt"
                name="createdAt"
                data-cy="createdAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.idempotencyKey.expiresAt')}
                id="idempotency-key-expiresAt"
                name="expiresAt"
                data-cy="expiresAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                id="idempotency-key-member"
                name="member"
                data-cy="member"
                label={translate('loyaltySystemApp.idempotencyKey.member')}
                type="select"
                required
              >
                <option value="" key="0" />
                {members
                  ? members.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.qrCode}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/idempotency-key" replace variant="info">
                <FontAwesomeIcon icon="arrow-left" />
                &nbsp;
                <span className="d-none d-md-inline">
                  <Translate contentKey="entity.action.back">Back</Translate>
                </span>
              </Button>
              &nbsp;
              <Button variant="primary" id="save-entity" data-cy="entityCreateSaveButton" type="submit" disabled={updating}>
                <FontAwesomeIcon icon="save" />
                &nbsp;
                <Translate contentKey="entity.action.save">Save</Translate>
              </Button>
            </ValidatedForm>
          )}
        </Col>
      </Row>
    </div>
  );
};

export default IdempotencyKeyUpdate;
