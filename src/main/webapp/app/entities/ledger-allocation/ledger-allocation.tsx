import React, { useEffect, useState } from 'react';
import { Button, Table } from 'react-bootstrap';
import { Translate, getSortState } from 'react-jhipster';
import { Link, useLocation, useNavigate } from 'react-router';

import { faSort, faSortDown, faSortUp } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { overrideSortStateWithQueryParams } from 'app/shared/util/entity-utils';
import { ASC, DESC } from 'app/shared/util/pagination.constants';

import { getEntities } from './ledger-allocation.reducer';

export const LedgerAllocation = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [sortState, setSortState] = useState(overrideSortStateWithQueryParams(getSortState(pageLocation, 'id'), pageLocation.search));

  const ledgerAllocationList = useAppSelector(state => state.ledgerAllocation.entities);
  const loading = useAppSelector(state => state.ledgerAllocation.loading);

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
      <h2 id="ledger-allocation-heading" data-cy="LedgerAllocationHeading">
        <Translate contentKey="loyaltySystemApp.ledgerAllocation.home.title">Ledger Allocations</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.ledgerAllocation.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/ledger-allocation/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.ledgerAllocation.home.createLabel">Create new Ledger Allocation</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {ledgerAllocationList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.ledgerAllocation.id">ID</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('points')}>
                  <Translate contentKey="loyaltySystemApp.ledgerAllocation.points">Points</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('points')} />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.ledgerAllocation.spendLedger">Spend Ledger</Translate>{' '}
                  <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.ledgerAllocation.earnLedger">Earn Ledger</Translate>{' '}
                  <FontAwesomeIcon icon="sort" />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {ledgerAllocationList.map(ledgerAllocation => (
                <tr key={`entity-${ledgerAllocation.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/ledger-allocation/${ledgerAllocation.id}`} variant="link" size="sm">
                      {ledgerAllocation.id}
                    </Button>
                  </td>
                  <td>{ledgerAllocation.points}</td>
                  <td>
                    {ledgerAllocation.spendLedger ? (
                      <Link to={`/ledger/${ledgerAllocation.spendLedger.id}`}>{ledgerAllocation.spendLedger.id}</Link>
                    ) : (
                      ''
                    )}
                  </td>
                  <td>
                    {ledgerAllocation.earnLedger ? (
                      <Link to={`/ledger/${ledgerAllocation.earnLedger.id}`}>{ledgerAllocation.earnLedger.id}</Link>
                    ) : (
                      ''
                    )}
                  </td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button
                        as={Link as any}
                        to={`/ledger-allocation/${ledgerAllocation.id}`}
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
                        to={`/ledger-allocation/${ledgerAllocation.id}/edit`}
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
                        onClick={() => (globalThis.location.href = `/ledger-allocation/${ledgerAllocation.id}/delete`)}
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
              <Translate contentKey="loyaltySystemApp.ledgerAllocation.home.notFound">No Ledger Allocations found</Translate>
            </div>
          )
        )}
      </div>
    </div>
  );
};

export default LedgerAllocation;
