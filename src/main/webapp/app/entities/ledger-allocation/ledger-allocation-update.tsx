import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getLedgers } from 'app/entities/ledger/ledger.reducer';

import { createEntity, getEntity, reset, updateEntity } from './ledger-allocation.reducer';

export const LedgerAllocationUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const ledgers = useAppSelector(state => state.ledger.entities);
  const ledgerAllocationEntity = useAppSelector(state => state.ledgerAllocation.entity);
  const loading = useAppSelector(state => state.ledgerAllocation.loading);
  const updating = useAppSelector(state => state.ledgerAllocation.updating);
  const updateSuccess = useAppSelector(state => state.ledgerAllocation.updateSuccess);

  const handleClose = () => {
    navigate('/ledger-allocation');
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getLedgers({}));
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
    if (values.points !== undefined && typeof values.points !== 'number') {
      values.points = Number(values.points);
    }

    const entity = {
      ...ledgerAllocationEntity,
      ...values,
      spendLedger: ledgers.find(it => it.id.toString() === values.spendLedger?.toString()),
      earnLedger: ledgers.find(it => it.id.toString() === values.earnLedger?.toString()),
    };

    if (isNew) {
      dispatch(createEntity(entity));
    } else {
      dispatch(updateEntity(entity));
    }
  };

  const defaultValues = () =>
    isNew
      ? {}
      : {
          ...ledgerAllocationEntity,
          spendLedger: ledgerAllocationEntity?.spendLedger?.id,
          earnLedger: ledgerAllocationEntity?.earnLedger?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.ledgerAllocation.home.createOrEditLabel" data-cy="LedgerAllocationCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.ledgerAllocation.home.createOrEditLabel">Create or edit a LedgerAllocation</Translate>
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
                  id="ledger-allocation-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.ledgerAllocation.points')}
                id="ledger-allocation-points"
                name="points"
                data-cy="points"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                id="ledger-allocation-spendLedger"
                name="spendLedger"
                data-cy="spendLedger"
                label={translate('loyaltySystemApp.ledgerAllocation.spendLedger')}
                type="select"
              >
                <option value="" key="0" />
                {ledgers
                  ? ledgers.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField
                id="ledger-allocation-earnLedger"
                name="earnLedger"
                data-cy="earnLedger"
                label={translate('loyaltySystemApp.ledgerAllocation.earnLedger')}
                type="select"
              >
                <option value="" key="0" />
                {ledgers
                  ? ledgers.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/ledger-allocation" replace variant="info">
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

export default LedgerAllocationUpdate;
