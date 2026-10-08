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

import { getEntities } from './tier-history.reducer';

export const TierHistory = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [sortState, setSortState] = useState(overrideSortStateWithQueryParams(getSortState(pageLocation, 'id'), pageLocation.search));

  const tierHistoryList = useAppSelector(state => state.tierHistory.entities);
  const loading = useAppSelector(state => state.tierHistory.loading);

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
      <h2 id="tier-history-heading" data-cy="TierHistoryHeading">
        <Translate contentKey="loyaltySystemApp.tierHistory.home.title">Tier Histories</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.tierHistory.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/tier-history/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.tierHistory.home.createLabel">Create new Tier History</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {tierHistoryList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.tierHistory.id">ID</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('reason')}>
                  <Translate contentKey="loyaltySystemApp.tierHistory.reason">Reason</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('reason')} />
                </th>
                <th className="hand" onClick={sort('periodSpending')}>
                  <Translate contentKey="loyaltySystemApp.tierHistory.periodSpending">Period Spending</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('periodSpending')} />
                </th>
                <th className="hand" onClick={sort('changedAt')}>
                  <Translate contentKey="loyaltySystemApp.tierHistory.changedAt">Changed At</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('changedAt')} />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.tierHistory.member">Member</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.tierHistory.fromTier">From Tier</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.tierHistory.toTier">To Tier</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {tierHistoryList.map(tierHistory => (
                <tr key={`entity-${tierHistory.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/tier-history/${tierHistory.id}`} variant="link" size="sm">
                      {tierHistory.id}
                    </Button>
                  </td>
                  <td>
                    <Translate contentKey={`loyaltySystemApp.TierChangeReason.${tierHistory.reason}`} />
                  </td>
                  <td>{tierHistory.periodSpending}</td>
                  <td>
                    {tierHistory.changedAt ? <TextFormat type="date" value={tierHistory.changedAt} format={APP_DATE_FORMAT} /> : null}
                  </td>
                  <td>{tierHistory.member ? <Link to={`/member/${tierHistory.member.id}`}>{tierHistory.member.qrCode}</Link> : ''}</td>
                  <td>
                    {tierHistory.fromTier ? (
                      <Link to={`/membership-tier/${tierHistory.fromTier.id}`}>{tierHistory.fromTier.name}</Link>
                    ) : (
                      ''
                    )}
                  </td>
                  <td>
                    {tierHistory.toTier ? <Link to={`/membership-tier/${tierHistory.toTier.id}`}>{tierHistory.toTier.name}</Link> : ''}
                  </td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button
                        as={Link as any}
                        to={`/tier-history/${tierHistory.id}`}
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
                        to={`/tier-history/${tierHistory.id}/edit`}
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
                        onClick={() => (globalThis.location.href = `/tier-history/${tierHistory.id}/delete`)}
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
              <Translate contentKey="loyaltySystemApp.tierHistory.home.notFound">No Tier Histories found</Translate>
            </div>
          )
        )}
      </div>
    </div>
  );
};

export default TierHistory;
