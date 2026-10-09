import React, { useEffect, useState } from 'react';
import { Button, Table } from 'react-bootstrap';
import { TextFormat, Translate, getSortState } from 'react-jhipster';
import { Link, useLocation, useNavigate } from 'react-router';

import { faSort, faSortDown, faSortUp } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';
import { overrideSortStateWithQueryParams } from 'app/shared/util/entity-utils';
import { ASC, DESC } from 'app/shared/util/pagination.constants';

import { getEntities } from './idempotency-key.reducer';

export const IdempotencyKey = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [sortState, setSortState] = useState(overrideSortStateWithQueryParams(getSortState(pageLocation, 'id'), pageLocation.search));

  const idempotencyKeyList = useAppSelector(state => state.idempotencyKey.entities);
  const loading = useAppSelector(state => state.idempotencyKey.loading);

  const getAllEntities = () => {
    dispatch(
      getEntities({
        sort: `${sortState.sort},${sortState.order}`,
      }),
    );
  };

  const sortEntities = () => {
    getAllEntities();
    const endURL = `?sort=${sortState.sort},${sortState.order}`;
    if (pageLocation.search !== endURL) {
      navigate(`${pageLocation.pathname}${endURL}`);
    }
  };

  useEffect(() => {
    sortEntities();
  }, [sortState.order, sortState.sort]);

  const sort = p => () => {
    setSortState({
      ...sortState,
      order: sortState.order === ASC ? DESC : ASC,
      sort: p,
    });
  };

  const handleSyncList = () => {
    sortEntities();
  };

  const getSortIconByFieldName = (fieldName: string) => {
    const sortFieldName = sortState.sort;
    const { order } = sortState;
    if (sortFieldName !== fieldName) {
      return faSort;
    }
    return order === ASC ? faSortUp : faSortDown;
  };

  return (
    <div>
      <h2 id="idempotency-key-heading" data-cy="IdempotencyKeyHeading">
        <Translate contentKey="loyaltySystemApp.idempotencyKey.home.title">Idempotency Keys</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.idempotencyKey.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/idempotency-key/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.idempotencyKey.home.createLabel">Create new Idempotency Key</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {idempotencyKeyList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.idempotencyKey.id">ID</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('idKey')}>
                  <Translate contentKey="loyaltySystemApp.idempotencyKey.idKey">Id Key</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('idKey')} />
                </th>
                <th className="hand" onClick={sort('responseSnapshot')}>
                  <Translate contentKey="loyaltySystemApp.idempotencyKey.responseSnapshot">Response Snapshot</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('responseSnapshot')} />
                </th>
                <th className="hand" onClick={sort('createdAt')}>
                  <Translate contentKey="loyaltySystemApp.idempotencyKey.createdAt">Created At</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('createdAt')} />
                </th>
                <th className="hand" onClick={sort('expiresAt')}>
                  <Translate contentKey="loyaltySystemApp.idempotencyKey.expiresAt">Expires At</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('expiresAt')} />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.idempotencyKey.member">Member</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {idempotencyKeyList.map(idempotencyKey => (
                <tr key={`entity-${idempotencyKey.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/idempotency-key/${idempotencyKey.id}`} variant="link" size="sm">
                      {idempotencyKey.id}
                    </Button>
                  </td>
                  <td>{idempotencyKey.idKey}</td>
                  <td>{idempotencyKey.responseSnapshot}</td>
                  <td>
                    {idempotencyKey.createdAt ? <TextFormat type="date" value={idempotencyKey.createdAt} format={APP_DATE_FORMAT} /> : null}
                  </td>
                  <td>
                    {idempotencyKey.expiresAt ? <TextFormat type="date" value={idempotencyKey.expiresAt} format={APP_DATE_FORMAT} /> : null}
                  </td>
                  <td>
                    {idempotencyKey.member ? <Link to={`/member/${idempotencyKey.member.id}`}>{idempotencyKey.member.qrCode}</Link> : ''}
                  </td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button
                        as={Link as any}
                        to={`/idempotency-key/${idempotencyKey.id}`}
                        variant="info"
                        size="sm"
                        data-cy="entityDetailsButton"
                      >
                        <FontAwesomeIcon icon="eye" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.view">View</Translate>
                        </span>
                      </Button>
                      <Button
                        as={Link as any}
                        to={`/idempotency-key/${idempotencyKey.id}/edit`}
                        variant="primary"
                        size="sm"
                        data-cy="entityEditButton"
                      >
                        <FontAwesomeIcon icon="pencil-alt" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.edit">Edit</Translate>
                        </span>
                      </Button>
                      <Button
                        onClick={() => (globalThis.location.href = `/idempotency-key/${idempotencyKey.id}/delete`)}
                        variant="danger"
                        size="sm"
                        data-cy="entityDeleteButton"
                      >
                        <FontAwesomeIcon icon="trash" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.delete">Delete</Translate>
                        </span>
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        ) : (
          !loading && (
            <div className="alert alert-warning">
              <Translate contentKey="loyaltySystemApp.idempotencyKey.home.notFound">No Idempotency Keys found</Translate>
            </div>
          )
        )}
      </div>
    </div>
  );
};

export default IdempotencyKey;
