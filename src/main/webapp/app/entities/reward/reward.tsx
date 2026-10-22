import React, { useEffect, useState } from 'react';
import { Button, Table } from 'react-bootstrap';
import { JhiItemCount, JhiPagination, Translate, getPaginationState } from 'react-jhipster';
import { Link, useLocation, useNavigate } from 'react-router';

import { faSort, faSortDown, faSortUp } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { overridePaginationStateWithQueryParams } from 'app/shared/util/entity-utils';
import { ASC, DESC, ITEMS_PER_PAGE, SORT } from 'app/shared/util/pagination.constants';

import { getEntities } from './reward.reducer';

export const Reward = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [paginationState, setPaginationState] = useState(
    overridePaginationStateWithQueryParams(getPaginationState(pageLocation, ITEMS_PER_PAGE, 'id'), pageLocation.search),
  );

  const rewardList = useAppSelector(state => state.reward.entities);
  const loading = useAppSelector(state => state.reward.loading);
  const totalItems = useAppSelector(state => state.reward.totalItems);

  const getAllEntities = () => {
    dispatch(
      getEntities({
        page: paginationState.activePage - 1,
        size: paginationState.itemsPerPage,
        sort: `${paginationState.sort},${paginationState.order}`,
      }),
    );
  };

  const sortEntities = () => {
    getAllEntities();
    const endURL = `?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`;
    if (pageLocation.search !== endURL) {
      navigate(`${pageLocation.pathname}${endURL}`);
    }
  };

  useEffect(() => {
    sortEntities();
  }, [paginationState.activePage, paginationState.order, paginationState.sort]);

  useEffect(() => {
    const params = new URLSearchParams(pageLocation.search);
    const page = params.get('page');
    const sort = params.get(SORT);
    if (page && sort) {
      const sortSplit = sort.split(',');
      setPaginationState({
        ...paginationState,
        activePage: +page,
        sort: sortSplit[0],
        order: sortSplit[1],
      });
    }
  }, [pageLocation.search]);

  const sort = p => () => {
    setPaginationState({
      ...paginationState,
      order: paginationState.order === ASC ? DESC : ASC,
      sort: p,
    });
  };

  const handlePagination = currentPage =>
    setPaginationState({
      ...paginationState,
      activePage: currentPage,
    });

  const handleSyncList = () => {
    sortEntities();
  };

  const getSortIconByFieldName = (fieldName: string) => {
    const sortFieldName = paginationState.sort;
    const { order } = paginationState;
    if (sortFieldName !== fieldName) {
      return faSort;
    }
    return order === ASC ? faSortUp : faSortDown;
  };

  return (
    <div>
      <h2 id="reward-heading" data-cy="RewardHeading">
        <Translate contentKey="loyaltySystemApp.reward.home.title">Rewards</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.reward.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/reward/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.reward.home.createLabel">Create new Reward</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {rewardList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.reward.id">ID</Translate> <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('name')}>
                  <Translate contentKey="loyaltySystemApp.reward.name">Name</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('name')} />
                </th>
                <th className="hand" onClick={sort('description')}>
                  <Translate contentKey="loyaltySystemApp.reward.description">Description</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('description')} />
                </th>
                <th className="hand" onClick={sort('discountType')}>
                  <Translate contentKey="loyaltySystemApp.reward.discountType">Discount Type</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('discountType')} />
                </th>
                <th className="hand" onClick={sort('discountValue')}>
                  <Translate contentKey="loyaltySystemApp.reward.discountValue">Discount Value</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('discountValue')} />
                </th>
                <th className="hand" onClick={sort('minInvoiceAmount')}>
                  <Translate contentKey="loyaltySystemApp.reward.minInvoiceAmount">Min Invoice Amount</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('minInvoiceAmount')} />
                </th>
                <th className="hand" onClick={sort('pointsRequired')}>
                  <Translate contentKey="loyaltySystemApp.reward.pointsRequired">Points Required</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('pointsRequired')} />
                </th>
                <th className="hand" onClick={sort('stockQuantity')}>
                  <Translate contentKey="loyaltySystemApp.reward.stockQuantity">Stock Quantity</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('stockQuantity')} />
                </th>
                <th className="hand" onClick={sort('validityDays')}>
                  <Translate contentKey="loyaltySystemApp.reward.validityDays">Validity Days</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('validityDays')} />
                </th>
                <th className="hand" onClick={sort('status')}>
                  <Translate contentKey="loyaltySystemApp.reward.status">Status</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('status')} />
                </th>
                <th className="hand" onClick={sort('version')}>
                  <Translate contentKey="loyaltySystemApp.reward.version">Version</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('version')} />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rewardList.map(reward => (
                <tr key={`entity-${reward.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/reward/${reward.id}`} variant="link" size="sm">
                      {reward.id}
                    </Button>
                  </td>
                  <td>{reward.name}</td>
                  <td>{reward.description}</td>
                  <td>
                    <Translate contentKey={`loyaltySystemApp.DiscountType.${reward.discountType}`} />
                  </td>
                  <td>{reward.discountValue}</td>
                  <td>{reward.minInvoiceAmount}</td>
                  <td>{reward.pointsRequired}</td>
                  <td>{reward.stockQuantity}</td>
                  <td>{reward.validityDays}</td>
                  <td>
                    <Translate contentKey={`loyaltySystemApp.RewardStatus.${reward.status}`} />
                  </td>
                  <td>{reward.version}</td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button as={Link as any} to={`/reward/${reward.id}`} variant="info" size="sm" data-cy="entityDetailsButton">
                        <FontAwesomeIcon icon="eye" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.view">View</Translate>
                        </span>
                      </Button>
                      <Button
                        as={Link as any}
                        to={`/reward/${reward.id}/edit?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`}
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
                        onClick={() =>
                          (globalThis.location.href = `/reward/${reward.id}/delete?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`)
                        }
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
              <Translate contentKey="loyaltySystemApp.reward.home.notFound">No Rewards found</Translate>
            </div>
          )
        )}
      </div>
      {totalItems ? (
        <div className={rewardList && rewardList.length > 0 ? '' : 'd-none'}>
          <div className="justify-content-center d-flex">
            <JhiItemCount page={paginationState.activePage} total={totalItems} itemsPerPage={paginationState.itemsPerPage} i18nEnabled />
          </div>
          <div className="justify-content-center d-flex">
            <JhiPagination
              activePage={paginationState.activePage}
              onSelect={handlePagination}
              maxButtons={5}
              itemsPerPage={paginationState.itemsPerPage}
              totalItems={totalItems}
            />
          </div>
        </div>
      ) : (
        ''
      )}
    </div>
  );
};

export default Reward;
