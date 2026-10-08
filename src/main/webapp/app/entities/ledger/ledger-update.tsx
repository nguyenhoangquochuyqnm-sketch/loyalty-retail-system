import React, { useEffect } from 'react';
import { Button, Col, FormText, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getInvoices } from 'app/entities/invoice/invoice.reducer';
import { getEntities as getLedgers } from 'app/entities/ledger/ledger.reducer';
import { getEntities as getVouchers } from 'app/entities/voucher/voucher.reducer';
import { getEntities as getWallets } from 'app/entities/wallet/wallet.reducer';
import { LedgerEntryType } from 'app/shared/model/enumerations/ledger-entry-type.model';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './ledger.reducer';

export const LedgerUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const wallets = useAppSelector(state => state.wallet.entities);
  const invoices = useAppSelector(state => state.invoice.entities);
  const vouchers = useAppSelector(state => state.voucher.entities);
  const ledgers = useAppSelector(state => state.ledger.entities);
  const ledgerEntity = useAppSelector(state => state.ledger.entity);
  const loading = useAppSelector(state => state.ledger.loading);
  const updating = useAppSelector(state => state.ledger.updating);
  const updateSuccess = useAppSelector(state => state.ledger.updateSuccess);
  const ledgerEntryTypeValues = Object.keys(LedgerEntryType);

  const handleClose = () => {
    navigate(`/ledger${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getWallets({}));
    dispatch(getInvoices({}));
    dispatch(getVouchers({}));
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
    if (values.pointsDelta !== undefined && typeof values.pointsDelta !== 'number') {
      values.pointsDelta = Number(values.pointsDelta);
    }
    values.expiresAt = convertDateTimeToServer(values.expiresAt);
    values.createdAt = convertDateTimeToServer(values.createdAt);

    const entity = {
      ...ledgerEntity,
      ...values,
      wallet: wallets.find(it => it.id.toString() === values.wallet?.toString()),
      invoice: invoices.find(it => it.id.toString() === values.invoice?.toString()),
      voucher: vouchers.find(it => it.id.toString() === values.voucher?.toString()),
      referenceLedger: ledgers.find(it => it.id.toString() === values.referenceLedger?.toString()),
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
          expiresAt: displayDefaultDateTime(),
          createdAt: displayDefaultDateTime(),
        }
      : {
          entryType: 'EARN',
          ...ledgerEntity,
          expiresAt: convertDateTimeFromServer(ledgerEntity.expiresAt),
          createdAt: convertDateTimeFromServer(ledgerEntity.createdAt),
          wallet: ledgerEntity?.wallet?.id,
          invoice: ledgerEntity?.invoice?.id,
          voucher: ledgerEntity?.voucher?.id,
          referenceLedger: ledgerEntity?.referenceLedger?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.ledger.home.createOrEditLabel" data-cy="LedgerCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.ledger.home.createOrEditLabel">Create or edit a Ledger</Translate>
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
                  id="ledger-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.ledger.entryType')}
                id="ledger-entryType"
                name="entryType"
                data-cy="entryType"
                type="select"
              >
                {ledgerEntryTypeValues.map(ledgerEntryType => (
                  <option value={ledgerEntryType} key={ledgerEntryType}>
                    {translate(`loyaltySystemApp.LedgerEntryType.${ledgerEntryType}`)}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label={translate('loyaltySystemApp.ledger.pointsDelta')}
                id="ledger-pointsDelta"
                name="pointsDelta"
                data-cy="pointsDelta"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.ledger.expiresAt')}
                id="ledger-expiresAt"
                name="expiresAt"
                data-cy="expiresAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.ledger.createdAt')}
                id="ledger-createdAt"
                name="createdAt"
                data-cy="createdAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                id="ledger-wallet"
                name="wallet"
                data-cy="wallet"
                label={translate('loyaltySystemApp.ledger.wallet')}
                type="select"
                required
              >
                <option value="" key="0" />
                {wallets
                  ? wallets.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <ValidatedField
                id="ledger-invoice"
                name="invoice"
                data-cy="invoice"
                label={translate('loyaltySystemApp.ledger.invoice')}
                type="select"
              >
                <option value="" key="0" />
                {invoices
                  ? invoices.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.invoiceNo}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField
                id="ledger-voucher"
                name="voucher"
                data-cy="voucher"
                label={translate('loyaltySystemApp.ledger.voucher')}
                type="select"
              >
                <option value="" key="0" />
                {vouchers
                  ? vouchers.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.code}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField
                id="ledger-referenceLedger"
                name="referenceLedger"
                data-cy="referenceLedger"
                label={translate('loyaltySystemApp.ledger.referenceLedger')}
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
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/ledger" replace variant="info">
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

export default LedgerUpdate;
